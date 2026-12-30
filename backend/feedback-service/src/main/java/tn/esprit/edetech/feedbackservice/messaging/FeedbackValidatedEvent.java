package tn.esprit.edetech.feedbackservice.messaging;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Événement publié sur oral-platform.events lorsqu'un formateur valide ou ajuste un feedback.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record FeedbackValidatedEvent(
        Long feedbackId,
        Long recordingId,
        Long userId,
        String status,
        Double averageScore
) {
}
