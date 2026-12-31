package com.edetech.recordservice.service;

import com.edetech.recordservice.entity.*;
import com.edetech.recordservice.exception.RecordingConflictException;
import com.edetech.recordservice.exception.RecordingNotFoundException;
import com.edetech.recordservice.repository.RecordingRepository;
import com.edetech.recordservice.repository.StatusHistoryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Seul endroit où le statut d'un enregistrement change.
 *
 * <p>Chaque méthode est une transaction courte : le statut PROCESSING est donc visible
 * pendant la transcription, et chaque changement est historisé.</p>
 */
@Service
@Transactional
public class RecordingLifecycleService {

    private static final int MAX_REASON_LENGTH = 500;

    private final RecordingRepository recordingRepository;
    private final StatusHistoryRepository historyRepository;

    public RecordingLifecycleService(RecordingRepository recordingRepository,
                                     StatusHistoryRepository historyRepository) {
        this.recordingRepository = recordingRepository;
        this.historyRepository = historyRepository;
    }

    /** Enregistre un dépôt dont tous les contrôles ont réussi : UPLOADED puis VALIDATED. */
    public Recording createValidated(Recording recording) {
        recording.setStatus(RecordingStatus.UPLOADED);
        Recording saved = recordingRepository.saveAndFlush(recording);
        historyRepository.save(new StatusHistory(saved.getId(), null, RecordingStatus.UPLOADED, null));
        moveTo(saved, RecordingStatus.VALIDATED, "Format, taille, duree et doublon verifies");
        return saved;
    }

    public Recording startProcessing(Long id) {
        Recording recording = lock(id);
        moveTo(recording, RecordingStatus.PROCESSING, null);
        recording.setFailureReason(null);
        return recording;
    }

    public RecordingTranscribedEvent completeTranscription(Long id, TranscriptionResult result) {
        Recording recording = lock(id);
        moveTo(recording, RecordingStatus.TRANSCRIBED, null);

        Transcript transcript = new Transcript();
        transcript.setRecording(recording);
        transcript.setText(result.text());
        transcript.setConfidence(result.confidence());
        recording.setTranscript(transcript);
        recordingRepository.saveAndFlush(recording);

        return toEvent(recording);
    }

    public void fail(Long id, String reason) {
        Recording recording = lock(id);
        String message = reason == null ? "Erreur inconnue" : reason;
        message = message.substring(0, Math.min(message.length(), MAX_REASON_LENGTH));
        moveTo(recording, RecordingStatus.FAILED, message);
        recording.setFailureReason(message);
    }

    public Recording markAnalyzed(Long id) {
        Recording recording = lock(id);
        moveTo(recording, RecordingStatus.ANALYZED, "Signale par analysis-service");
        return recording;
    }

    public void markEventPublished(Long id) {
        lock(id).setEventPublished(true);
    }

    /**
     * Note la décision du formateur. Ce n'est pas une étape du cycle de vie : le feedback
     * peut arriver avant la fin de l'analyse, puis être ajusté.
     *
     * @return faux si l'enregistrement n'existe pas ou appartient à un autre utilisateur
     */
    public boolean recordFeedback(Long id, Long userId, FeedbackStatus status) {
        Recording recording = recordingRepository.findByIdForUpdate(id).orElse(null);
        if (recording == null || !recording.getUserId().equals(userId)) return false;
        recording.setFeedbackStatus(status);
        return true;
    }

    static RecordingTranscribedEvent toEvent(Recording recording) {
        Transcript transcript = recording.getTranscript();
        return new RecordingTranscribedEvent(
                recording.getId(), recording.getUserId(), transcript.getId(), recording.getSessionId(),
                recording.getMode(), recording.getLanguage(), recording.getDurationSeconds(),
                transcript.getText(), transcript.getConfidence(), transcript.getCreatedAt());
    }

    private Recording lock(Long id) {
        return recordingRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new RecordingNotFoundException(id));
    }

    private void moveTo(Recording recording, RecordingStatus next, String reason) {
        RecordingStatus current = recording.getStatus();
        if (!current.canTransitionTo(next)) {
            throw new RecordingConflictException("INVALID_STATUS_TRANSITION",
                    "Transition interdite : " + current + " vers " + next);
        }
        recording.setStatus(next);
        historyRepository.save(new StatusHistory(recording.getId(), current, next, reason));
    }
}
