package com.edetech.recordservice.service;

import com.edetech.recordservice.config.RabbitConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Publie RecordingTranscribed sur RabbitMQ et attend la confirmation du broker. */
@Component
@ConditionalOnProperty(name = "recording.events.publisher", havingValue = "rabbit", matchIfMissing = true)
public class RabbitRecordingEventPublisher implements RecordingEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(RabbitRecordingEventPublisher.class);
    private static final long CONFIRM_TIMEOUT_MS = 5_000;

    private final RabbitTemplate rabbitTemplate;

    public RabbitRecordingEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    @Override
    public void publishRecordingTranscribed(RecordingTranscribedEvent event) {
        rabbitTemplate.invoke(operations -> {
            operations.convertAndSend(RabbitConfig.EXCHANGE, RabbitConfig.ROUTING_KEY, event);
            operations.waitForConfirmsOrDie(CONFIRM_TIMEOUT_MS);
            return null;
        });
        log.info("RecordingTranscribed publie sur RabbitMQ [recordingId={}]", event.recordingId());
    }
}
