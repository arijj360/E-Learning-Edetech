package tn.esprit.edetech.feedbackservice.messaging;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import tn.esprit.edetech.feedbackservice.config.RabbitMQConfig;
import tn.esprit.edetech.feedbackservice.dto.analysis.AnalysisCompletedEvent;
import tn.esprit.edetech.feedbackservice.repositories.FeedbackRepository;
import tn.esprit.edetech.feedbackservice.services.FeedbackService;

/**
 * Consommateur RabbitMQ écoutant analysis.completed pour générer le feedback de manière idempotente.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class AnalysisEventConsumer {

    private final FeedbackRepository feedbackRepository;
    private final FeedbackService feedbackService;

    @RabbitListener(queues = RabbitMQConfig.ANALYSIS_COMPLETED_QUEUE)
    public void handleAnalysisCompleted(AnalysisCompletedEvent event) {
        if (event == null || event.recordingId() == null) {
            log.warn("Événement analysis.completed ignoré car recordingId est null");
            return;
        }
        if (feedbackRepository.existsByRecordingId(event.recordingId())) {
            log.info("Feedback déjà généré pour recordingId={}, message ignoré (idempotence)", event.recordingId());
            return;
        }
        log.info("Réception analysis.completed pour recordingId={}, userId={}", event.recordingId(), event.userId());
        feedbackService.generateFeedbackFromAnalysis(event.recordingId(), event.userId());
    }
}
