package tn.esprit.edetech.feedbackservice.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.util.List;

/**
 * Requête de création ou mise à jour complète d'un feedback pédagogique.
 */
public record FeedbackRequest(
        @NotNull(message = "L'identifiant de l'enregistrement est obligatoire")
        Long recordingId,
        @NotNull(message = "L'identifiant de l'apprenant est obligatoire")
        Long userId,
        String overallSummary,
        Double grammarScore,
        Double lexiconScore,
        Double intonationScore,
        String estimatedLevel,
        @Valid List<CorrectionRequest> corrections,
        @Valid List<ExerciseRequest> exercises
) {
}
