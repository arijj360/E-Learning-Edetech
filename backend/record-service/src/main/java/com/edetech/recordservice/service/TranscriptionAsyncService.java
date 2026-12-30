package com.edetech.recordservice.service;

import com.edetech.recordservice.entity.Recording;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

/**
 * Transcription en arrière-plan, dans le pool {@code transcriptionExecutor}.
 *
 * <p>Aucune transaction n'est ouverte pendant l'appel au moteur, qui peut être long :
 * chaque changement de statut passe par {@link RecordingLifecycleService}.</p>
 */
@Service
public class TranscriptionAsyncService {

    private static final Logger log = LoggerFactory.getLogger(TranscriptionAsyncService.class);

    private final RecordingLifecycleService lifecycle;
    private final SpeechToTextClient speechToTextClient;
    private final TranscribedEventDispatcher eventDispatcher;

    public TranscriptionAsyncService(RecordingLifecycleService lifecycle,
                                     SpeechToTextClient speechToTextClient,
                                     TranscribedEventDispatcher eventDispatcher) {
        this.lifecycle = lifecycle;
        this.speechToTextClient = speechToTextClient;
        this.eventDispatcher = eventDispatcher;
    }

    @Async("transcriptionExecutor")
    public void transcribeAsync(Long recordingId) {
        Recording recording;
        try {
            recording = lifecycle.startProcessing(recordingId);
        } catch (RuntimeException ex) {
            // Supprime entre-temps, ou deja pris en charge par une autre demande
            log.warn("Transcription ignoree [id={}] : {}", recordingId, ex.getMessage());
            return;
        }

        RecordingTranscribedEvent event;
        try {
            TranscriptionResult result =
                    speechToTextClient.transcribe(recording.getFilePath(), recording.getLanguage());
            event = lifecycle.completeTranscription(recordingId, result);
        } catch (Exception | LinkageError ex) { // LinkageError : bibliotheque native Vosk absente
            log.error("Echec de la transcription [id={}]", recordingId, ex);
            lifecycle.fail(recordingId, ex.getMessage());
            return;
        }

        log.info("Transcription terminee [id={}, confiance={}]", recordingId, event.confidence());
        eventDispatcher.dispatch(event);
    }
}
