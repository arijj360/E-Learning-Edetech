package com.edetech.recordservice.service;

import com.edetech.recordservice.config.RabbitConfig;
import com.edetech.recordservice.entity.FeedbackStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Reçoit les feedbacks validés par un formateur dans feedback-service.
 *
 * <p>Un message reçu deux fois est sans effet. En cas d'exception, il est retenté
 * (voir {@code spring.rabbitmq.listener.simple.retry}).</p>
 */
@Component
@ConditionalOnProperty(name = "recording.events.publisher", havingValue = "rabbit", matchIfMissing = true)
public class FeedbackValidatedListener {

    private static final Logger log = LoggerFactory.getLogger(FeedbackValidatedListener.class);

    private final RecordingLifecycleService lifecycle;

    public FeedbackValidatedListener(RecordingLifecycleService lifecycle) {
        this.lifecycle = lifecycle;
    }

    @RabbitListener(queues = RabbitConfig.FEEDBACK_QUEUE)
    public void onFeedbackValidated(FeedbackValidatedEvent event) {
        FeedbackStatus status = toStatus(event.status());
        if (status == null || event.recordingId() == null) {
            // feedback-service publie aussi quand le formateur ne valide pas (AUTO_GENERATED)
            log.info("Feedback non valide, ignore : {}", event);
            return;
        }
        if (lifecycle.recordFeedback(event.recordingId(), event.userId(), status)) {
            log.info("Feedback recu [recordingId={}, status={}]", event.recordingId(), status);
        } else {
            log.warn("Feedback ignore : enregistrement absent ou autre proprietaire [recordingId={}, userId={}]",
                    event.recordingId(), event.userId());
        }
    }

    private static FeedbackStatus toStatus(String value) {
        for (FeedbackStatus status : FeedbackStatus.values()) {
            if (status.name().equals(value)) return status;
        }
        return null;
    }
}
