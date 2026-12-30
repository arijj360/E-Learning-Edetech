package tn.esprit.edetech.feedbackservice.dto.analysis;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Pause détectée dans l'enregistrement par analysis-service.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PauseDto(Double debut, Integer dureeMs) {
}
