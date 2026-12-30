package tn.esprit.edetech.feedbackservice.messaging;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Événement publié sur edetech.events lors de la création d'un feedback (consommé par user-progress-service).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record FeedbackCreatedEvent(
        Long feedbackId,
        Long userId,
        String estimatedLevel,
        Double averageScore
) {
}
