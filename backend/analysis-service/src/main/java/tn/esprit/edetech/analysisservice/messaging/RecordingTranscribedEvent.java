package tn.esprit.edetech.analysisservice.messaging;

import java.time.LocalDateTime;

/**
 * Evenement publie par record-service quand une transcription est terminee.
 * Les champs doivent rester alignes avec record-service.
 *
 * @param recordingId     identifiant de l'enregistrement
 * @param userId          proprietaire
 * @param transcriptId    identifiant de la transcription
 * @param sessionId       session d'examen ou de simulation (peut etre null)
 * @param mode            TRAINING, SIMULATION ou EXAM
 * @param language        FR ou EN
 * @param durationSeconds duree de l'audio
 * @param text            texte transcrit
 * @param confidence      confiance de la transcription (0 a 1)
 * @param timestamp       fin de la transcription
 */
public record RecordingTranscribedEvent(
        Long recordingId,
        Long userId,
        Long transcriptId,
        Long sessionId,
        String mode,
        String language,
        Integer durationSeconds,
        String text,
        Double confidence,
        LocalDateTime timestamp
) {}
