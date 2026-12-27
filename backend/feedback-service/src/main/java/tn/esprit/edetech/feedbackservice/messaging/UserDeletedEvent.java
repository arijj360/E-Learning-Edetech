package tn.esprit.edetech.feedbackservice.messaging;

/**
 * Event published by user-progress-service when a user is deleted.
 * Consumed here to remove all feedbacks belonging to that user.
 */
public record UserDeletedEvent(Long userId) {
}
