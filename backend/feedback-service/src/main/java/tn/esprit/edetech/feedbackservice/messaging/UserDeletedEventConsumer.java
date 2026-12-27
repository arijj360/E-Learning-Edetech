package tn.esprit.edetech.feedbackservice.messaging;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import tn.esprit.edetech.feedbackservice.services.FeedbackService;

/**
 * Asynchronous consumer: when a user is deleted in user-progress-service,
 * all feedbacks of that user are removed here (eventual consistency).
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class UserDeletedEventConsumer {

    private final FeedbackService feedbackService;

    @RabbitListener(queues = RabbitConfig.USER_DELETED_QUEUE)
    public void onUserDeleted(UserDeletedEvent event) {
        try {
            int deleted = feedbackService.deleteFeedbacksByUserId(event.userId());
            log.info("Asynchronous cleanup: deleted {} feedback(s) of user {}", deleted, event.userId());
        } catch (Exception ex) {
            log.error("Failed to clean up feedbacks of user {}: {}", event.userId(), ex.getMessage(), ex);
            throw ex; // requeue via retry policy
        }
    }
}
