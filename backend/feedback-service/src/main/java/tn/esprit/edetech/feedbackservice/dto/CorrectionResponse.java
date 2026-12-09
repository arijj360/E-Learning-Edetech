package tn.esprit.edetech.feedbackservice.dto;

import tn.esprit.edetech.feedbackservice.entities.Correction;
import tn.esprit.edetech.feedbackservice.entities.CorrectionType;

/**
 * Représentation DTO d'une correction exposée par l'API.
 */
public record CorrectionResponse(
        Long id,
        CorrectionType type,
        String originalSegment,
        String suggestedReformulation,
        String explanation,
        Boolean recurrentError
) {
    public static CorrectionResponse fromEntity(Correction c) {
        return new CorrectionResponse(
                c.getId(),
                c.getType(),
                c.getOriginalSegment(),
                c.getSuggestedReformulation(),
                c.getExplanation(),
                c.getRecurrentError()
        );
    }
}
