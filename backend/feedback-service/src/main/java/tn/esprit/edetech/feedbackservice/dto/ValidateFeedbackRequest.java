package tn.esprit.edetech.feedbackservice.dto;

import jakarta.validation.constraints.NotNull;

/**
 * Requête permettant au formateur de valider ou d'ajuster l'évaluation automatique.
 */
public record ValidateFeedbackRequest(
        @NotNull(message = "L'identifiant du formateur est obligatoire")
        Long trainerId,
        String comment,
        Double adjustedGrammarScore,
        Double adjustedLexiconScore,
        Boolean validated
) {
}
