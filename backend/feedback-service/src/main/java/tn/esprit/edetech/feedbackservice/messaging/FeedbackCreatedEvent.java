package tn.esprit.edetech.feedbackservice.messaging;

/**
 * Event published asynchronously after a feedback is created.
 * Consumed by user-progress-service to notify the user and record the result.
 */
public record FeedbackCreatedEvent(
        Long feedbackId,
        Long userId,
        String estimatedLevel,
        Double averageScore) {
}
