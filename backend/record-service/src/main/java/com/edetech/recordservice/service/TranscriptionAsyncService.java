package com.edetech.recordservice.service;

import com.edetech.recordservice.entity.Recording;
import com.edetech.recordservice.entity.RecordingStatus;
import com.edetech.recordservice.entity.Transcript;
import com.edetech.recordservice.repository.RecordingRepository;
import com.edetech.recordservice.repository.TranscriptRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * Service dedie a la transcription asynchrone des enregistrements audio.
 *
 * <p>Separe du {@link RecordingServiceImpl} pour respecter le principe de
 * responsabilite unique (SRP) et permettre de remplacer facilement le moteur
 * Speech-to-Text sans toucher a la logique metier principale.</p>
 *
 * <p>Toutes les methodes annotees {@link Async} s'executent dans le pool
 * {@code transcriptionExecutor} defini dans
 * {@link com.edetech.recordservice.config.AsyncConfig}.</p>
 */
@Service
public class TranscriptionAsyncService {

    private static final Logger log = LoggerFactory.getLogger(TranscriptionAsyncService.class);

    private final RecordingRepository   recordingRepository;
    private final TranscriptRepository  transcriptRepository;
    private final SpeechToTextClient    speechToTextClient;
    private final RecordingEventPublisher eventPublisher;

    public TranscriptionAsyncService(
            RecordingRepository recordingRepository,
            TranscriptRepository transcriptRepository,
            SpeechToTextClient speechToTextClient,
            RecordingEventPublisher eventPublisher) {
        this.recordingRepository  = recordingRepository;
        this.transcriptRepository = transcriptRepository;
        this.speechToTextClient   = speechToTextClient;
        this.eventPublisher       = eventPublisher;
    }

    /**
     * Lance la transcription d'un enregistrement en arriere-plan.
     *
     * <p>Cycle :</p>
     * <ol>
     *   <li>Passe le statut en {@code PROCESSING}</li>
     *   <li>Appelle le client STT (peut prendre plusieurs secondes)</li>
     *   <li>Cree l'entite {@link Transcript} et passe le statut en {@code TRANSCRIBED}</li>
     *   <li>Publie un evenement {@link RecordingTranscribedEvent}</li>
     *   <li>En cas d'erreur : statut {@code FAILED}</li>
     * </ol>
     *
     * @param recordingId identifiant de l'enregistrement a transcrire
     */
    @Async("transcriptionExecutor")
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.REQUIRES_NEW)
    public void transcribeAsync(Long recordingId) {
        log.info("Debut de la transcription [id={}]", recordingId);

        Recording recording = recordingRepository.findById(recordingId).orElse(null);
        if (recording == null) {
            log.warn("Enregistrement introuvable, transcription annulee [id={}]", recordingId);
            return;
        }

        try {
            // 1 — Passe en PROCESSING
            recording.setStatus(RecordingStatus.PROCESSING);
            recordingRepository.save(recording);

            // 2 — Appel STT
            // TODO: remplacer par un vrai appel HTTP vers Whisper/Vosk
            TranscriptionResult result = speechToTextClient.transcribe(
                    recording.getFilePath(),
                    recording.getLanguage()
            );

            // 3 — Sauvegarde du transcript
            Transcript transcript = new Transcript();
            transcript.setRecording(recording);
            transcript.setText(result.text());
            transcript.setConfidence(result.confidence());
            transcriptRepository.save(transcript);

            // 4 — Met a jour le statut
            recording.setTranscript(transcript);
            recording.setStatus(RecordingStatus.TRANSCRIBED);
            recordingRepository.save(recording);

            // 5 — Publie l'evenement (log en dev, Kafka/SNS en prod)
            eventPublisher.publishRecordingTranscribed(
                    new RecordingTranscribedEvent(
                            recording.getId(),
                            recording.getUserId(),
                            transcript.getId(),
                            LocalDateTime.now()
                    )
            );

            log.info("Transcription terminee [id={}, confiance={}]", recordingId, result.confidence());

        } catch (Exception ex) {
            log.error("Echec de la transcription [id={}] — {}", recordingId, ex.getMessage(), ex);
            recordingRepository.findById(recordingId).ifPresent(r -> {
                r.setStatus(RecordingStatus.FAILED);
                recordingRepository.save(r);
            });
        }
    }
}
