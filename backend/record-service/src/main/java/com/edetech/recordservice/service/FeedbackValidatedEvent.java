package com.edetech.recordservice.service;

/**
 * Événement publié par feedback-service quand un formateur traite un feedback.
 * Les champs doivent rester alignés avec feedback-service.
 *
 * @param feedbackId   identifiant du feedback
 * @param recordingId  enregistrement concerné
 * @param userId       apprenant concerné
 * @param status       AUTO_GENERATED, VALIDATED ou ADJUSTED
 * @param averageScore moyenne des scores
 */
public record FeedbackValidatedEvent(
        Long feedbackId,
        Long recordingId,
        Long userId,
        String status,
        Double averageScore
) {}
