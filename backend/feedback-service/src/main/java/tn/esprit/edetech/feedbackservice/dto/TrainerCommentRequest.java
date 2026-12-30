package tn.esprit.edetech.feedbackservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Requête permettant au formateur d'ajouter un commentaire sur un feedback.
 */
public record TrainerCommentRequest(
        @NotNull(message = "L'identifiant du formateur est obligatoire")
        Long trainerId,
        @NotBlank(message = "Le commentaire ne peut pas être vide")
        String comment
) {
}
