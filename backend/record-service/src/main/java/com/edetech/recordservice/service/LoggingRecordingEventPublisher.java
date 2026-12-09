package com.edetech.recordservice.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Implementation bouchon de {@link RecordingEventPublisher}.
 *
 * <p>Publie les evenements sous forme de log JSON structure.
 * A remplacer par une implementation Kafka/RabbitMQ/SNS en production.</p>
 */
@Component
public class LoggingRecordingEventPublisher implements RecordingEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(LoggingRecordingEventPublisher.class);

    @Override
    public void publishRecordingTranscribed(RecordingTranscribedEvent event) {
        log.info(
                "EVENT RecordingTranscribed — recordingId={} userId={} transcriptId={} timestamp={}",
                event.recordingId(),
                event.userId(),
                event.transcriptId(),
                event.timestamp()
        );
    }
}
