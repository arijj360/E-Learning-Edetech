package com.edetech.recordservice.service;

import com.edetech.recordservice.entity.RecordingStatus;
import com.edetech.recordservice.repository.RecordingRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Remet les événements RecordingTranscribed au broker.
 *
 * <p>Si RabbitMQ est arrêté, l'événement reste marqué « non publié » et il est renvoyé
 * automatiquement. Un événement peut donc arriver deux fois : le consommateur doit
 * ignorer un {@code recordingId} déjà traité.</p>
 */
@Component
public class TranscribedEventDispatcher {

    private static final Logger log = LoggerFactory.getLogger(TranscribedEventDispatcher.class);

    private final RecordingEventPublisher publisher;
    private final RecordingLifecycleService lifecycle;
    private final RecordingRepository recordingRepository;

    public TranscribedEventDispatcher(RecordingEventPublisher publisher, RecordingLifecycleService lifecycle,
                                      RecordingRepository recordingRepository) {
        this.publisher = publisher;
        this.lifecycle = lifecycle;
        this.recordingRepository = recordingRepository;
    }

    /** @return vrai si le broker a bien reçu l'événement */
    public boolean dispatch(RecordingTranscribedEvent event) {
        try {
            publisher.publishRecordingTranscribed(event);
            lifecycle.markEventPublished(event.recordingId());
            return true;
        } catch (RuntimeException ex) {
            log.warn("Evenement non publie, nouvel essai plus tard [recordingId={}] : {}",
                    event.recordingId(), ex.getMessage());
            return false;
        }
    }

    @Scheduled(fixedDelayString = "${recording.events.retry-delay-ms}",
            initialDelayString = "${recording.events.retry-delay-ms}")
    void retryPending() {
        var pending = recordingRepository.findTop50ByStatusInAndEventPublishedFalseOrderByIdAsc(
                List.of(RecordingStatus.TRANSCRIBED, RecordingStatus.ANALYZED));
        for (var recording : pending) {
            if (!dispatch(RecordingLifecycleService.toEvent(recording))) return; // broker indisponible
        }
    }
}
