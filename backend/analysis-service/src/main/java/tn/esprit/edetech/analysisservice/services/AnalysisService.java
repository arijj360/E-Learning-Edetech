package tn.esprit.edetech.analysisservice.services;

import tn.esprit.edetech.analysisservice.entities.Analysis;
import tn.esprit.edetech.analysisservice.messaging.RecordingTranscribedEvent;

import java.util.Optional;

public interface AnalysisService {

    String hello();

    /**
     * Analyse une transcription recue de record-service, puis le notifie.
     * Un meme evenement (recordingId + fin de transcription) n'est analyse qu'une fois.
     */
    Analysis analyzeTranscription(RecordingTranscribedEvent event);

    Optional<Analysis> findByRecordingId(Long recordingId);
}
