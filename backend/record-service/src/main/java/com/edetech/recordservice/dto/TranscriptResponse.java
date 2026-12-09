package com.edetech.recordservice.dto;

import com.edetech.recordservice.entity.Transcript;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

/**
 * Résultat de transcription exposé par l'API.
 *
 * @param id          identifiant de la transcription
 * @param recordingId identifiant de l'enregistrement source
 * @param text        texte transcrit
 * @param confidence  score de confiance du moteur STT (0.0 – 1.0)
 * @param createdAt   date/heure de création
 */
@Schema(description = "Résultat de la transcription Speech-to-Text")
public record TranscriptResponse(

        @Schema(description = "Identifiant de la transcription", example = "7")
        Long id,

        @Schema(description = "Identifiant de l'enregistrement source", example = "1")
        Long recordingId,

        @Schema(description = "Texte transcrit", example = "Bonjour, je m'appelle Alice.")
        String text,

        @Schema(description = "Score de confiance entre 0 et 1", example = "0.92")
        Double confidence,

        @Schema(description = "Date/heure de création (ISO-8601)")
        LocalDateTime createdAt

) {
    /** Fabrique un DTO à partir de l'entité persistée. */
    public static TranscriptResponse from(Transcript transcript) {
        return new TranscriptResponse(
                transcript.getId(),
                transcript.getRecording().getId(),
                transcript.getText(),
                transcript.getConfidence(),
                transcript.getCreatedAt()
        );
    }
}
