package tn.esprit.edetech.feedbackservice.messaging;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import tn.esprit.edetech.feedbackservice.config.RabbitMQConfig;
import tn.esprit.edetech.feedbackservice.services.FeedbackService;

/**
 * Consommateur RabbitMQ écoutant user.deleted pour nettoyer les feedbacks d'un utilisateur supprimé.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class UserDeletedEventConsumer {

    private final FeedbackService feedbackService;

    @RabbitListener(queues = RabbitMQConfig.USER_DELETED_QUEUE)
    public void handleUserDeleted(UserDeletedEvent event) {
        if (event == null || event.userId() == null) {
            log.warn("Événement user.deleted ignoré car userId est null");
            return;
        }
        log.info("Réception user.deleted pour userId={}, suppression des feedbacks associés", event.userId());
        feedbackService.deleteFeedbacksByUserId(event.userId());
    }
}
