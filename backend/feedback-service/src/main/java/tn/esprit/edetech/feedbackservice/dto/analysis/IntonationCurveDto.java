package tn.esprit.edetech.feedbackservice.dto.analysis;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

/**
 * Courbe d'intonation fournie par analysis-service.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record IntonationCurveDto(List<Double> points) {
}
