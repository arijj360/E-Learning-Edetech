package com.edetech.recordservice.service;

import com.edetech.recordservice.config.RecordingRules;
import com.edetech.recordservice.dto.RecordingResponse;
import com.edetech.recordservice.dto.RecordingUpdateRequest;
import com.edetech.recordservice.dto.StatusHistoryResponse;
import com.edetech.recordservice.dto.TranscriptResponse;
import com.edetech.recordservice.entity.Recording;
import com.edetech.recordservice.entity.RecordingMode;
import com.edetech.recordservice.entity.RecordingStatus;
import com.edetech.recordservice.exception.InvalidRecordingException;
import com.edetech.recordservice.exception.RecordingConflictException;
import com.edetech.recordservice.exception.RecordingLockedException;
import com.edetech.recordservice.exception.RecordingNotFoundException;
import com.edetech.recordservice.exception.TranscriptNotReadyException;
import com.edetech.recordservice.repository.RecordingRepository;
import com.edetech.recordservice.repository.StatusHistoryRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/** Contrôles métier, stockage du fichier et lancement de la transcription. */
@Service
public class RecordingServiceImpl implements RecordingService {

    private static final Logger log = LoggerFactory.getLogger(RecordingServiceImpl.class);

    private static final long MAX_SIZE_BYTES = 10L * 1024 * 1024; // 10 Mo
    private static final int MAX_FILE_NAME_LENGTH = 255;
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("wav", "mp3", "ogg");

    private final RecordingRepository recordingRepository;
    private final StatusHistoryRepository historyRepository;
    private final RecordingLifecycleService lifecycle;
    private final TranscriptionAsyncService transcriptionAsyncService;
    private final AudioDecoder audioDecoder;
    private final RecordingRules rules;
    private final Path storage;

    public RecordingServiceImpl(
            RecordingRepository recordingRepository,
            StatusHistoryRepository historyRepository,
            RecordingLifecycleService lifecycle,
            TranscriptionAsyncService transcriptionAsyncService,
            AudioDecoder audioDecoder,
            RecordingRules rules,
            @Value("${recording.storage.path}") String storagePath) {
        this.recordingRepository = recordingRepository;
        this.historyRepository = historyRepository;
        this.lifecycle = lifecycle;
        this.transcriptionAsyncService = transcriptionAsyncService;
        this.audioDecoder = audioDecoder;
        this.rules = rules;
        this.storage = Path.of(storagePath).toAbsolutePath().normalize();
    }

    // ── Dépôt ─────────────────────────────────────────────────────────────────

    @Override
    public RecordingResponse upload(MultipartFile file, Long userId, String language,
                                    RecordingMode mode, Long sessionId) {
        validateParameters(file, userId, language, mode, sessionId);
        RecordingRules.Rule rule = rules.of(mode);

        String originalName = sanitizeFileName(file.getOriginalFilename());
        String extension = extractExtension(originalName);
        byte[] content = read(file);
        audioDecoder.checkSignature(content, extension);

        String hash = sha256(content);
        recordingRepository.findByUserIdAndContentHash(userId, hash).ifPresent(existing -> {
            throw new RecordingConflictException("DUPLICATE_RECORDING",
                    "Cet audio a deja ete depose [id=" + existing.getId() + "]");
        });
        Integer attempt = nextAttempt(rule, userId, sessionId, mode);

        Path target = storage.resolve(UUID.randomUUID() + "." + extension);
        Recording saved;
        try {
            store(content, target);
            double seconds = audioDecoder.measureSeconds(target);
            checkDuration(seconds, rule, mode);

            Recording recording = new Recording();
            recording.setUserId(userId);
            recording.setLanguage(language.toUpperCase(Locale.ROOT));
            recording.setFileName(originalName);
            recording.setFilePath(target.toString());
            recording.setContentHash(hash);
            recording.setDurationSeconds((int) Math.round(seconds));
            recording.setMode(mode);
            recording.setSessionId(sessionId);
            recording.setAttemptNumber(attempt);
            recording.setLocked(rule.locked());
            saved = lifecycle.createValidated(recording);
        } catch (DataIntegrityViolationException ex) {
            deleteQuietly(target);
            throw new RecordingConflictException("CONCURRENT_UPLOAD",
                    "Un depot identique ou une autre tentative est arrive en meme temps");
        } catch (RuntimeException ex) {
            deleteQuietly(target);
            throw ex;
        }

        log.info("Enregistrement valide [id={}, userId={}, mode={}]", saved.getId(), userId, mode);
        startTranscription(saved.getId());
        return RecordingResponse.from(saved);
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
        if (recording.getTranscript() == null) {
            throw new TranscriptNotReadyException(recording.getStatus());
        }
        return TranscriptResponse.from(recording.getTranscript());
    }

    @Override
    @Transactional(readOnly = true)
    public List<StatusHistoryResponse> history(Long id) {
        findOrThrow(id);
        return historyRepository.findByRecordingIdOrderByIdAsc(id).stream()
                .map(StatusHistoryResponse::from).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<RecordingResponse> list(Long userId, Pageable pageable) {
        return recordingRepository.findByUserId(userId, pageable).map(RecordingResponse::from);
    }

    // ── Modification ──────────────────────────────────────────────────────────

    @Override
    @Transactional
    public RecordingResponse update(Long id, RecordingUpdateRequest request) {
        Recording recording = findForUpdate(id);
        checkNotLocked(recording);

        if (request.fileName() == null && request.language() == null) {
            throw new InvalidRecordingException("Au moins un champ est requis : fileName ou language");
        }
        // Tout est valide avant de modifier l'entite
        if (request.fileName() != null) {
            validateFileName(request.fileName());
        }
        if (request.language() != null) {
            validateLanguage(request.language());
        }

        if (request.fileName() != null) {
            recording.setFileName(sanitizeFileName(request.fileName()));
        }
        if (request.language() != null) {
            recording.setLanguage(request.language().toUpperCase(Locale.ROOT));
        }

        log.info("Enregistrement modifie [id={}]", id);
        return RecordingResponse.from(recordingRepository.save(recording));
    }

    @Override
    public RecordingResponse retry(Long id) {
        Recording recording = findOrThrow(id);
        if (recording.getStatus() != RecordingStatus.FAILED) {
            throw new RecordingConflictException("INVALID_STATUS_TRANSITION",
                    "Seule une transcription FAILED peut etre relancee (statut " + recording.getStatus() + ")");
        }
        startTranscription(id);
        return RecordingResponse.from(findOrThrow(id));
    }

    @Override
    public RecordingResponse markAnalyzed(Long id) {
        return RecordingResponse.from(lifecycle.markAnalyzed(id));
    }

    // ── Suppression ───────────────────────────────────────────────────────────

    @Override
    @Transactional
    public void delete(Long id) {
        Recording recording = findForUpdate(id);
        checkNotLocked(recording);
        if (recording.getStatus() == RecordingStatus.PROCESSING) {
            throw new RecordingConflictException("TRANSCRIPTION_IN_PROGRESS",
                    "Suppression impossible pendant la transcription");
        }

        try {
            Files.deleteIfExists(Path.of(recording.getFilePath()));
        } catch (IOException ex) {
            throw new IllegalStateException("Impossible de supprimer le fichier audio [id=" + id + "]", ex);
        }

        historyRepository.deleteByRecordingId(id);
        recordingRepository.delete(recording);
        log.info("Enregistrement supprime [id={}]", id);
    }

    // ── Règles ────────────────────────────────────────────────────────────────

    private void validateParameters(MultipartFile file, Long userId, String language,
                                    RecordingMode mode, Long sessionId) {
        if (file == null || file.isEmpty()) {
            throw new InvalidRecordingException("Un fichier audio est obligatoire");
        }
        if (userId == null || userId < 1) {
            throw new InvalidRecordingException("userId doit etre un entier positif");
        }
        validateLanguage(language);
        if (mode == RecordingMode.EXAM && sessionId == null) {
            throw new InvalidRecordingException("sessionId est obligatoire en mode EXAM");
        }
        if (file.getSize() > MAX_SIZE_BYTES) {
            throw new InvalidRecordingException("Le fichier audio ne doit pas depasser 10 Mo");
        }
        validateFileName(file.getOriginalFilename());
    }

    private void validateLanguage(String language) {
        if (language == null || !(language.equalsIgnoreCase("FR") || language.equalsIgnoreCase("EN"))) {
            throw new InvalidRecordingException("La langue doit etre FR ou EN");
        }
    }

    private void validateFileName(String name) {
        if (name == null || !ALLOWED_EXTENSIONS.contains(extractExtension(name))) {
            throw new InvalidRecordingException("Formats acceptes : .wav, .mp3, .ogg");
        }
        if (name.length() > MAX_FILE_NAME_LENGTH) {
            throw new InvalidRecordingException("Nom de fichier trop long (255 caracteres maximum)");
        }
    }

    private Integer nextAttempt(RecordingRules.Rule rule, Long userId, Long sessionId, RecordingMode mode) {
        if (rule.maxAttempts() == 0 || sessionId == null) return null;
        int used = recordingRepository.countByUserIdAndSessionIdAndMode(userId, sessionId, mode);
        if (used >= rule.maxAttempts()) {
            throw new RecordingConflictException("ATTEMPTS_EXHAUSTED",
                    "Nombre maximal de tentatives atteint (" + rule.maxAttempts() + ") pour la session " + sessionId);
        }
        return used + 1;
    }

    private void checkDuration(double seconds, RecordingRules.Rule rule, RecordingMode mode) {
        if (seconds < rule.minSeconds() || seconds > rule.maxSeconds()) {
            throw new InvalidRecordingException(String.format(Locale.ROOT,
                    "Duree de %.1f s refusee : le mode %s impose entre %d et %d secondes",
                    seconds, mode, rule.minSeconds(), rule.maxSeconds()));
        }
    }

    private void checkNotLocked(Recording recording) {
        if (recording.isLocked()) {
            throw new RecordingLockedException(recording.getId());
        }
    }

    // ── Utilitaires ───────────────────────────────────────────────────────────

    private void startTranscription(Long id) {
        try {
            transcriptionAsyncService.transcribeAsync(id);
        } catch (TaskRejectedException ex) {
            log.warn("File de transcription pleine [id={}]", id);
            if (findOrThrow(id).getStatus() != RecordingStatus.FAILED) {
                lifecycle.fail(id, "File de transcription pleine, relancez plus tard");
            }
        }
    }

    private Recording findOrThrow(Long id) {
        return recordingRepository.findById(id).orElseThrow(() -> new RecordingNotFoundException(id));
    }

    private Recording findForUpdate(Long id) {
        return recordingRepository.findByIdForUpdate(id).orElseThrow(() -> new RecordingNotFoundException(id));
    }

    private byte[] read(MultipartFile file) {
        try {
            return file.getBytes();
        } catch (IOException ex) {
            throw new IllegalStateException("Lecture du fichier envoye impossible", ex);
        }
    }

    private void store(byte[] content, Path target) {
        try {
            Files.createDirectories(storage);
            Files.write(target, content);
        } catch (IOException ex) {
            throw new IllegalStateException("Stockage du fichier audio impossible", ex);
        }
    }

    private void deleteQuietly(Path path) {
        try {
            Files.deleteIfExists(path);
        } catch (IOException ex) {
            log.warn("Fichier refuse non supprime : {}", path, ex);
        }
    }

    private String sha256(byte[] content) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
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
        return Path.of(originalFilename).getFileName().toString();
    }
}
