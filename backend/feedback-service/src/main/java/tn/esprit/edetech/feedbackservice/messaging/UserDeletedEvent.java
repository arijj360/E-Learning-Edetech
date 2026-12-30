package tn.esprit.edetech.feedbackservice.messaging;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Événement consommé depuis edetech.events lors de la suppression d'un utilisateur dans user-progress-service.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record UserDeletedEvent(Long userId) {
}
