package com.oralis.userprogress.messaging;

/**
 * Event published by feedback-service after a feedback is created.
 * Consumed here to notify the user of the result of his work.
 */
public record FeedbackCreatedEvent(
        Long feedbackId,
        Long userId,
        String estimatedLevel,
        Double averageScore) {
}
