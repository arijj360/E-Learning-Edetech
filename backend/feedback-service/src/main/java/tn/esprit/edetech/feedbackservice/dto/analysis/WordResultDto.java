package tn.esprit.edetech.feedbackservice.dto.analysis;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;
import java.util.Map;

/**
 * Résultat mot par mot reçu depuis analysis-service.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record WordResultDto(
        String mot,
        Double debut,
        Double scorePronoc,
        List<Map<String, Object>> phonemes
) {
}
