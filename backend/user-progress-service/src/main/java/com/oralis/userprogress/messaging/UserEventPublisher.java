package com.oralis.userprogress.messaging;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

/**
 * Asynchronous producer: announces that a user was deleted so that
 * feedback-service can clean up his feedbacks (eventual consistency,
 * complements the synchronous Feign delete).
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class UserEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    public void publishUserDeleted(Long userId) {
        try {
            rabbitTemplate.convertAndSend(RabbitConfig.EVENT_EXCHANGE, RabbitConfig.USER_DELETED_KEY,
                    new UserDeletedEvent(userId));
            log.info("Published user.deleted event for userId={}", userId);
        } catch (Exception ex) {
            log.error("Failed to publish user.deleted event for userId={}: {}", userId, ex.getMessage());
        }
    }
}
