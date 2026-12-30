package tn.esprit.edetech.feedbackservice.dto.analysis;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Événement asynchrone émis par analysis-service lorsque l'analyse d'un enregistrement est terminée.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record AnalysisCompletedEvent(
        Long analysisId,
        Long recordingId,
        Long userId,
        String status
) {
}
