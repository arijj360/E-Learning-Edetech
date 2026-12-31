package com.edetech.recordservice.dto;

import com.edetech.recordservice.entity.FeedbackStatus;
import com.edetech.recordservice.entity.Recording;
import com.edetech.recordservice.entity.RecordingMode;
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
 * @param durationSeconds durée en secondes, mesurée par le serveur
 * @param status          statut courant dans le cycle de vie
 * @param mode            entraînement, simulation ou examen
 * @param sessionId       session d'examen ou de simulation
 * @param attemptNumber   numéro de tentative (examen)
 * @param locked          vrai si la modification et la suppression sont interdites
 * @param failureReason   raison du dernier échec de transcription
 * @param eventPublished  vrai si RecordingTranscribed a été reçu par le broker
 * @param feedbackStatus  décision du formateur, null si aucun feedback validé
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

        @Schema(description = "Durée en secondes, mesurée par le serveur", example = "120")
        Integer durationSeconds,

        @Schema(description = "Statut du cycle de vie")
        RecordingStatus status,

        @Schema(description = "Mode de l'enregistrement")
        RecordingMode mode,

        @Schema(description = "Session d'examen ou de simulation", example = "7")
        Long sessionId,

        @Schema(description = "Numéro de tentative (examen uniquement)", example = "1")
        Integer attemptNumber,

        @Schema(description = "Vrai si la modification et la suppression sont interdites")
        boolean locked,

        @Schema(description = "Raison du dernier échec de transcription")
        String failureReason,

        @Schema(description = "Vrai si l'événement RecordingTranscribed a été reçu par RabbitMQ")
        boolean eventPublished,

        @Schema(description = "Décision du formateur sur le feedback, null si aucun feedback validé")
        FeedbackStatus feedbackStatus,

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
                recording.getMode(),
                recording.getSessionId(),
                recording.getAttemptNumber(),
                recording.isLocked(),
                recording.getFailureReason(),
                recording.isEventPublished(),
                recording.getFeedbackStatus(),
                recording.getCreatedAt()
        );
    }
}
