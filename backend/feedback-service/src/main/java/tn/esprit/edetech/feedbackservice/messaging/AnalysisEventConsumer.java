package tn.esprit.edetech.feedbackservice.messaging;

import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import tn.esprit.edetech.feedbackservice.repositories.FeedbackRepository;
import tn.esprit.edetech.feedbackservice.services.FeedbackService;
import tn.esprit.edetech.feedbackservice.config.RabbitMQConfig;

@Component
public class AnalysisEventConsumer {
    private final FeedbackRepository repository;
    private final FeedbackService service;

    public AnalysisEventConsumer(FeedbackRepository repository, FeedbackService service) {
        this.repository = repository;
        this.service = service;
    }

    @RabbitListener(queues = RabbitMQConfig.ANALYSIS_QUEUE, concurrency = "1")
    public void receive(AnalysisCompletedEvent event) {
        try {
            var request = event.request();
            var existing = repository.findByRecordingId(request.recordingId());
            if (existing.isPresent()) {
                if (!request.userId().equals(existing.get().getUserId())) {
                    throw new IllegalArgumentException("Recording owner mismatch");
                }
                return;
            }
            service.createFeedback(request);
        } catch (RuntimeException e) {
            throw new AmqpRejectAndDontRequeueException("Inspect feedback.analysis-completed.failed", e);
        }
    }
}
