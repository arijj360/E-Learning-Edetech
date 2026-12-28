package tn.esprit.edetech.analysisservice.messaging;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import tn.esprit.edetech.analysisservice.config.RabbitConfig;
import tn.esprit.edetech.analysisservice.services.AnalysisService;

/**
 * Recoit les transcriptions terminees par record-service.
 * En cas d'exception, le message est retente (voir spring.rabbitmq.listener.simple.retry).
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class RecordingTranscribedListener {

    private final AnalysisService analysisService;

    @RabbitListener(queues = RabbitConfig.RECORDING_TRANSCRIBED_QUEUE)
    public void onRecordingTranscribed(RecordingTranscribedEvent event) {
        log.info("RecordingTranscribed recu [recordingId={}, mode={}]", event.recordingId(), event.mode());
        analysisService.analyzeTranscription(event);
    }
}
