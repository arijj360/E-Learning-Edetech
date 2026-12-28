package tn.esprit.edetech.analysisservice.messaging;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import tn.esprit.edetech.analysisservice.config.RabbitConfig;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/** Un message tel que record-service le publie doit etre lu correctement. */
class RecordingTranscribedMessageTest {

    @Test
    void readsMessagePublishedByRecordService() {
        String json = """
                { "recordingId": 1, "userId": 42, "transcriptId": 5, "sessionId": null,
                  "mode": "EXAM", "language": "FR", "durationSeconds": 60,
                  "text": "bonjour tout le monde", "confidence": 0.97,
                  "timestamp": "2026-12-18T16:50:17.123456" }
                """;
        MessageProperties props = new MessageProperties();
        props.setContentType(MessageProperties.CONTENT_TYPE_JSON);
        // record-service ajoute le nom de sa propre classe : il doit etre ignore
        props.setHeader("__TypeId__", "com.edetech.recordservice.service.RecordingTranscribedEvent");
        props.setInferredArgumentType(RecordingTranscribedEvent.class);

        Object converted = new RabbitConfig().jsonMessageConverter()
                .fromMessage(new Message(json.getBytes(StandardCharsets.UTF_8), props));

        assertThat(converted).isEqualTo(new RecordingTranscribedEvent(
                1L, 42L, 5L, null, "EXAM", "FR", 60, "bonjour tout le monde", 0.97,
                LocalDateTime.of(2026, 12, 18, 16, 50, 17, 123456000)));
    }
}
