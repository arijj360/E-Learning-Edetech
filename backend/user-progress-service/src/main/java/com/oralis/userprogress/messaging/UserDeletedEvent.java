package com.oralis.userprogress.messaging;

/**
 * Event published when a user is deleted; consumed by feedback-service
 * to remove all feedbacks of that user.
 */
public record UserDeletedEvent(Long userId) {
}
