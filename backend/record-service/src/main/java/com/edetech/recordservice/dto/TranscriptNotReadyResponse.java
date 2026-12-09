package com.edetech.recordservice.dto;

import com.edetech.recordservice.entity.RecordingStatus;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Corps de la réponse 409 retournée quand la transcription n'est pas encore prête.
 *
 * @param error         code d'erreur machine-readable
 * @param currentStatus statut courant de l'enregistrement
 */
@Schema(description = "Réponse quand la transcription n'est pas encore disponible")
public record TranscriptNotReadyResponse(

        @Schema(description = "Code d'erreur", example = "TRANSCRIPT_NOT_READY")
        String error,

        @Schema(description = "Statut courant de l'enregistrement")
        RecordingStatus currentStatus

) {}
