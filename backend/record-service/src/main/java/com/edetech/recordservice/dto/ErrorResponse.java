package com.edetech.recordservice.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Corps standard des réponses d'erreur.
 *
 * @param error   code d'erreur machine-readable (ex: {@code RECORDING_NOT_FOUND})
 * @param message message lisible par l'humain
 */
@Schema(description = "Corps d'une réponse d'erreur")
public record ErrorResponse(

        @Schema(description = "Code d'erreur", example = "RECORDING_NOT_FOUND")
        String error,

        @Schema(description = "Description de l'erreur", example = "Recording 42 was not found")
        String message

) {}
