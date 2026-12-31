package com.edetech.recordservice.service;

import com.edetech.recordservice.entity.Recording;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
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
    private final MeterRegistry metrics;

    public TranscriptionAsyncService(RecordingLifecycleService lifecycle,
                                     SpeechToTextClient speechToTextClient,
                                     TranscribedEventDispatcher eventDispatcher,
                                     MeterRegistry metrics) {
        this.lifecycle = lifecycle;
        this.speechToTextClient = speechToTextClient;
        this.eventDispatcher = eventDispatcher;
        this.metrics = metrics;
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
        Timer.Sample timer = Timer.start(metrics);
        try {
            TranscriptionResult result =
                    speechToTextClient.transcribe(recording.getFilePath(), recording.getLanguage());
            event = lifecycle.completeTranscription(recordingId, result);
        } catch (Exception | LinkageError ex) { // LinkageError : bibliotheque native Vosk absente
            log.error("Echec de la transcription [id={}]", recordingId, ex);
            record(timer, recording.getLanguage(), "failed");
            lifecycle.fail(recordingId, ex.getMessage());
            return;
        }
        record(timer, recording.getLanguage(), "ok");

        log.info("Transcription terminee [id={}, confiance={}]", recordingId, event.confidence());
        eventDispatcher.dispatch(event);
    }

    /** Nombre et duree des transcriptions, visibles dans Grafana. */
    private void record(Timer.Sample timer, String language, String result) {
        timer.stop(metrics.timer("recording.transcription", "language", language, "result", result));
    }
}
