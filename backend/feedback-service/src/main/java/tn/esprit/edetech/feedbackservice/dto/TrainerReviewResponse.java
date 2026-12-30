package tn.esprit.edetech.feedbackservice.dto;

import tn.esprit.edetech.feedbackservice.entities.TrainerReview;

import java.time.LocalDateTime;

/**
 * Représentation DTO d'une révision ou d'un commentaire du formateur.
 */
public record TrainerReviewResponse(
        Long id,
        Long trainerId,
        String comment,
        Double adjustedGrammarScore,
        Double adjustedLexiconScore,
        Boolean validated,
        LocalDateTime reviewedAt
) {
    public static TrainerReviewResponse fromEntity(TrainerReview r) {
        return new TrainerReviewResponse(
                r.getId(),
                r.getTrainerId(),
                r.getComment(),
                r.getAdjustedGrammarScore(),
                r.getAdjustedLexiconScore(),
                r.getValidated(),
                r.getReviewedAt()
        );
    }
}
