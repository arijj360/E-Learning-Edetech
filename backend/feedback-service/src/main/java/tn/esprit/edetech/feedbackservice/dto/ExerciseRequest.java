package tn.esprit.edetech.feedbackservice.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Requête de création ou mise à jour d'un exercice de remédiation.
 */
public record ExerciseRequest(
        Long userId,
        @NotBlank(message = "Le titre de l'exercice est obligatoire")
        String title,
        String targetCriterion,
        String targetLevel,
        String instructions,
        Boolean completed
) {
}
