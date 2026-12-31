package com.edetech.recordservice.service;

import com.edetech.recordservice.entity.RecordingStatus;
import com.edetech.recordservice.repository.RecordingRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Relance au démarrage les transcriptions interrompues par un arrêt du service.
 *
 * <p>Sans cela, elles resteraient en PROCESSING dans la base persistante. Suppose une seule
 * instance de record-service : une deuxième relancerait les transcriptions de la première.</p>
 */
@Component
public class InterruptedTranscriptionRecovery {

    private static final Logger log = LoggerFactory.getLogger(InterruptedTranscriptionRecovery.class);

    /** Les dépôts reçus après cette date sont traités normalement. */
    private final LocalDateTime startedAt = LocalDateTime.now();

    private final RecordingRepository recordingRepository;
    private final RecordingLifecycleService lifecycle;
    private final TranscriptionAsyncService transcriptionAsyncService;

    public InterruptedTranscriptionRecovery(RecordingRepository recordingRepository,
                                            RecordingLifecycleService lifecycle,
                                            TranscriptionAsyncService transcriptionAsyncService) {
        this.recordingRepository = recordingRepository;
        this.lifecycle = lifecycle;
        this.transcriptionAsyncService = transcriptionAsyncService;
    }

    @EventListener(ApplicationReadyEvent.class)
    void resume() {
        var interrupted = recordingRepository.findByStatusInAndCreatedAtBeforeOrderByIdAsc(
                List.of(RecordingStatus.VALIDATED, RecordingStatus.PROCESSING), startedAt);
        for (var recording : interrupted) {
            Long id = recording.getId();
            log.info("Transcription interrompue, relance [id={}]", id);
            // Passe par FAILED : la relance reste possible a la main si la file est pleine
            lifecycle.fail(id, "Interrompue par un arret du service");
            try {
                transcriptionAsyncService.transcribeAsync(id);
            } catch (TaskRejectedException ex) {
                log.warn("File de transcription pleine, relance manuelle necessaire [id={}]", id);
            }
        }
    }
}
