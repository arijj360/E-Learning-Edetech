package tn.esprit.edetech.feedbackservice.dto;

import tn.esprit.edetech.feedbackservice.entities.Exercise;

/**
 * Représentation DTO d'un exercice recommandé exposé par l'API.
 */
public record ExerciseResponse(
        Long id,
        Long userId,
        String title,
        String targetCriterion,
        String targetLevel,
        String instructions,
        Boolean completed
) {
    public static ExerciseResponse fromEntity(Exercise e) {
        return new ExerciseResponse(
                e.getId(),
                e.getUserId(),
                e.getTitle(),
                e.getTargetCriterion(),
                e.getTargetLevel(),
                e.getInstructions(),
                e.getCompleted()
        );
    }
}
