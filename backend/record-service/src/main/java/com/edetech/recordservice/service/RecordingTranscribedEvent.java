package com.edetech.recordservice.service;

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
 * @param timestamp     date/heure de fin de transcription
 */
public record RecordingTranscribedEvent(
        Long          recordingId,
        Long          userId,
        Long          transcriptId,
        LocalDateTime timestamp
) {}
