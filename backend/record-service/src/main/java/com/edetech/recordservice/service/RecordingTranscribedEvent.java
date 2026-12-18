package com.edetech.recordservice.service;

import com.edetech.recordservice.entity.RecordingMode;

import java.time.LocalDateTime;

/**
 * Événement émis lorsqu'une transcription est terminée avec succès.
 *
 * <p>Structure prête à être sérialisée en JSON pour un broker de messages
 * (Kafka, RabbitMQ, SNS…).</p>
 *
 * @param recordingId   identifiant de l'enregistrement source
 * @param userId        identifiant du propriétaire
 * @param transcriptId  identifiant de la transcription créée
 * @param sessionId       session d'examen ou de simulation (peut être null)
 * @param mode            TRAINING, SIMULATION ou EXAM
 * @param language        FR ou EN
 * @param durationSeconds durée de l'audio
 * @param text            texte transcrit
 * @param confidence      score de confiance (0 à 1)
 * @param timestamp     date/heure de fin de transcription
 */
public record RecordingTranscribedEvent(
        Long          recordingId,
        Long          userId,
        Long          transcriptId,
        Long          sessionId,
        RecordingMode mode,
        String        language,
        Integer       durationSeconds,
        String        text,
        Double        confidence,
        LocalDateTime timestamp
) {}
