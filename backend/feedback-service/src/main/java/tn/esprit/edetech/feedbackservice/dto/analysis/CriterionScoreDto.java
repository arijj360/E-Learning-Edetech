package tn.esprit.edetech.feedbackservice.dto.analysis;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Score d'un critère issu du microservice analysis-service.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record CriterionScoreDto(String critere, Double score) {
}
