package com.edetech.recordservice.dto;

import com.edetech.recordservice.entity.Recording;
import com.edetech.recordservice.entity.RecordingStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

/**
 * Représentation publique d'un enregistrement audio (lecture seule).
 *
 * @param id              identifiant unique
 * @param userId          propriétaire de l'enregistrement
 * @param language        code langue ("FR" ou "EN")
 * @param fileName        nom original du fichier uploadé
 * @param durationSeconds durée en secondes (null tant qu'elle n'est pas mesurée)
 * @param status          statut courant dans le cycle de vie
 * @param createdAt       date/heure de création
 */
@Schema(description = "Métadonnées d'un enregistrement audio")
public record RecordingResponse(

        @Schema(description = "Identifiant unique", example = "1")
        Long id,

        @Schema(description = "Identifiant de l'utilisateur propriétaire", example = "42")
        Long userId,

        @Schema(description = "Code langue ISO-639-1", example = "FR")
        String language,

        @Schema(description = "Nom original du fichier uploadé", example = "oral_exam.wav")
        String fileName,

        @Schema(description = "Durée en secondes (null si non encore calculée)", example = "120")
        Integer durationSeconds,

        @Schema(description = "Statut du cycle de vie")
        RecordingStatus status,

        @Schema(description = "Date/heure de création (ISO-8601)")
        LocalDateTime createdAt

) {
    /** Fabrique un DTO à partir de l'entité persistée. */
    public static RecordingResponse from(Recording recording) {
        return new RecordingResponse(
                recording.getId(),
                recording.getUserId(),
                recording.getLanguage(),
                recording.getFileName(),
                recording.getDurationSeconds(),
                recording.getStatus(),
                recording.getCreatedAt()
        );
    }
}
