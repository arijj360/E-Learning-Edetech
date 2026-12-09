package com.edetech.recordservice.service;

import com.edetech.recordservice.dto.RecordingResponse;
import com.edetech.recordservice.dto.TranscriptResponse;
import com.edetech.recordservice.entity.Recording;
import com.edetech.recordservice.entity.RecordingStatus;
import com.edetech.recordservice.exception.InvalidRecordingException;
import com.edetech.recordservice.exception.RecordingNotFoundException;
import com.edetech.recordservice.exception.TranscriptNotReadyException;
import com.edetech.recordservice.repository.RecordingRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * Implementation principale du {@link RecordingService}.
 *
 * <p>Responsabilites :</p>
 * <ul>
 *   <li>Validation de l'entree</li>
 *   <li>Stockage du fichier audio sur le systeme de fichiers</li>
 *   <li>Persistance des metadonnees en base</li>
 *   <li>Delegation de la transcription asynchrone a {@link TranscriptionAsyncService}</li>
 * </ul>
 */
@Service
public class RecordingServiceImpl implements RecordingService {

    private static final Logger log = LoggerFactory.getLogger(RecordingServiceImpl.class);

    private static final long MAX_SIZE_BYTES = 10L * 1024 * 1024; // 10 Mo
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("wav", "mp3", "ogg");

    private final RecordingRepository recordingRepository;
    private final TranscriptionAsyncService transcriptionAsyncService;
    private final String storagePath;

    public RecordingServiceImpl(
            RecordingRepository recordingRepository,
            TranscriptionAsyncService transcriptionAsyncService,
            @Value("${recording.storage.path}") String storagePath) {
        this.recordingRepository = recordingRepository;
        this.transcriptionAsyncService = transcriptionAsyncService;
        this.storagePath = storagePath;
    }

    // ── Upload ────────────────────────────────────────────────────────────────

    @Override
    public RecordingResponse upload(MultipartFile file, Long userId, String language) {
        validate(file, userId, language);

        Path storage = Path.of(storagePath).toAbsolutePath().normalize();
        String originalName = sanitizeFileName(file.getOriginalFilename());
        String extension    = extractExtension(originalName);
        Path   target       = storage.resolve(UUID.randomUUID() + "." + extension).normalize();

        // Protection path traversal
        if (!target.startsWith(storage)) {
            throw new InvalidRecordingException("Nom de fichier invalide");
        }

        try {
            Files.createDirectories(storage);
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            log.error("Impossible de stocker le fichier audio", ex);
            throw new InvalidRecordingException("Impossible de stocker le fichier audio");
        }

        Recording recording = new Recording();
        recording.setUserId(userId);
        recording.setLanguage(language.toUpperCase(Locale.ROOT));
        recording.setFileName(originalName);
        recording.setFilePath(target.toString());

        Recording saved = saveRecording(recording);
        log.info("Enregistrement cree [id={}, userId={}, langue={}]", saved.getId(), userId, language);

        // Lance la transcription en arriere-plan APRES le commit de la transaction
        transcriptionAsyncService.transcribeAsync(saved.getId());

        return RecordingResponse.from(saved);
    }

    /** Persiste l'entite dans une transaction dedicee afin que le commit soit effectif
     *  avant que le thread async ne commence a lire l'enregistrement. */
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.REQUIRES_NEW)
    public Recording saveRecording(Recording recording) {
        return recordingRepository.save(recording);
    }

    // ── Lecture ───────────────────────────────────────────────────────────────

    @Override
    @Transactional(readOnly = true)
    public RecordingResponse get(Long id) {
        return RecordingResponse.from(findOrThrow(id));
    }

    @Override
    @Transactional(readOnly = true)
    public TranscriptResponse transcript(Long id) {
        Recording recording = findOrThrow(id);
        if (recording.getStatus() != RecordingStatus.TRANSCRIBED || recording.getTranscript() == null) {
            throw new TranscriptNotReadyException(recording.getStatus());
        }
        return TranscriptResponse.from(recording.getTranscript());
    }

    @Override
    @Transactional(readOnly = true)
    public Page<RecordingResponse> list(Long userId, Pageable pageable) {
        return recordingRepository.findByUserId(userId, pageable).map(RecordingResponse::from);
    }

    // ── Suppression ───────────────────────────────────────────────────────────

    @Override
    @Transactional
    public void delete(Long id) {
        Recording recording = findOrThrow(id);

        try {
            boolean deleted = Files.deleteIfExists(Path.of(recording.getFilePath()));
            if (deleted) log.info("Fichier audio supprime [id={}]", id);
        } catch (IOException ex) {
            log.error("Impossible de supprimer le fichier audio [id={}]", id, ex);
            throw new InvalidRecordingException("Impossible de supprimer le fichier audio");
        }

        recordingRepository.delete(recording);
        log.info("Enregistrement supprime de la base [id={}]", id);
    }

    // ── Utilitaires privees ───────────────────────────────────────────────────

    private Recording findOrThrow(Long id) {
        return recordingRepository.findById(id)
                .orElseThrow(() -> new RecordingNotFoundException(id));
    }

    private void validate(MultipartFile file, Long userId, String language) {
        if (file == null || file.isEmpty()) {
            throw new InvalidRecordingException("Un fichier audio est obligatoire");
        }
        if (userId == null || userId < 1) {
            throw new InvalidRecordingException("userId doit etre un entier positif");
        }
        if (language == null || !(language.equalsIgnoreCase("FR") || language.equalsIgnoreCase("EN"))) {
            throw new InvalidRecordingException("La langue doit etre FR ou EN");
        }
        if (file.getSize() > MAX_SIZE_BYTES) {
            throw new InvalidRecordingException("Le fichier audio ne doit pas depasser 10 Mo");
        }
        String name = file.getOriginalFilename();
        if (name == null || !ALLOWED_EXTENSIONS.contains(extractExtension(name))) {
            throw new InvalidRecordingException("Formats acceptes : .wav, .mp3, .ogg");
        }
    }

    /** Extrait l'extension en minuscules. Retourne "" si absente. */
    private String extractExtension(String filename) {
        int dot = filename.lastIndexOf('.');
        return (dot < 1 || dot == filename.length() - 1)
                ? ""
                : filename.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    /** Extrait uniquement le nom de fichier (protection contre les paths). */
    private String sanitizeFileName(String originalFilename) {
        if (originalFilename == null) return "unnamed";
        return Path.of(originalFilename).getFileName().toString();
    }
}
