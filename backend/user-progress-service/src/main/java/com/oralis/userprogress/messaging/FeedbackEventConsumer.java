package com.oralis.userprogress.messaging;

import com.oralis.userprogress.dto.AlertRequest;
import com.oralis.userprogress.entity.AlertType;
import com.oralis.userprogress.exception.ResourceNotFoundException;
import com.oralis.userprogress.service.AlertService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * Asynchronous consumer: each new feedback triggers a user notification
 * (Alert), so the user is informed of the result of his work without any
 * blocking call between the two services.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class FeedbackEventConsumer {

    private final AlertService alertService;

    @RabbitListener(queues = RabbitConfig.FEEDBACK_CREATED_QUEUE)
    public void onFeedbackCreated(FeedbackCreatedEvent event) {
        try {
            String level = event.estimatedLevel() != null ? event.estimatedLevel() : "N/A";
            String score = event.averageScore() != null ? String.format("%.2f", event.averageScore()) : "N/A";

            AlertRequest alert = new AlertRequest(
                    event.userId(),
                    AlertType.ACHIEVEMENT,
                    "New feedback available: estimated level " + level
                            + ", average score " + score + ". Check your results!");

            alertService.createAlert(alert);
            log.info("Asynchronous notification created for user {} (feedbackId={})",
                    event.userId(), event.feedbackId());
        } catch (ResourceNotFoundException ex) {
            // user already deleted: nothing to notify, drop the message
            log.warn("feedback.created for unknown user {}: dropped", event.userId());
        } catch (Exception ex) {
            log.error("Failed to process feedback.created for user {}: {}", event.userId(), ex.getMessage(), ex);
            throw ex;
        }
    }
}
