package tn.esprit.edetech.feedbackservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import tn.esprit.edetech.feedbackservice.entities.CorrectionType;

/**
 * Requête de création ou mise à jour d'une correction linguistique.
 */
public record CorrectionRequest(
        @NotNull(message = "Le type de correction est obligatoire")
        CorrectionType type,
        @NotBlank(message = "Le segment original est obligatoire")
        String originalSegment,
        String suggestedReformulation,
        String explanation,
        Boolean recurrentError
) {
}
