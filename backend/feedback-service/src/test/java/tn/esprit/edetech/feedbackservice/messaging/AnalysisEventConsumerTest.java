package tn.esprit.edetech.feedbackservice.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import tn.esprit.edetech.feedbackservice.entities.Feedback;
import tn.esprit.edetech.feedbackservice.repositories.FeedbackRepository;
import tn.esprit.edetech.feedbackservice.services.FeedbackService;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AnalysisEventConsumerTest {
    private static final String JSON = """
        {"analysisId":"abc","userId":"42","recordingId":57,"level":"B2","eventId":"e",
         "criterionScores":[{"critere":"grammar","score":80},{"critere":"vocabulary","score":60},
                            {"critere":"task completion","score":0}]}
        """;

    @Test void mapsRealPayloadAndSkipsRedelivery() throws Exception {
        var event = new ObjectMapper().readValue(JSON, AnalysisCompletedEvent.class);
        var r = event.request();
        assertEquals(Long.valueOf(42), r.userId());
        assertEquals(Double.valueOf(60), r.lexiconScore());
        assertNull(r.intonationScore());
        assertNull(r.estimatedLevel());
        assertTrue(r.overallSummary().contains("task completion 0.0/100"));
        var repo = mock(FeedbackRepository.class);
        var service = mock(FeedbackService.class);
        var saved = new Feedback();
        saved.setUserId(42L);
        when(repo.findByRecordingId(57L)).thenReturn(Optional.empty()).thenReturn(Optional.of(saved));
        var consumer = new AnalysisEventConsumer(repo, service);
        consumer.receive(event);
        consumer.receive(event);
        verify(service, times(1)).createFeedback(r);
    }

    @Test void rejectsOutOfRangeScore() throws Exception {
        var event = new ObjectMapper().readValue(JSON.replace("80", "101"), AnalysisCompletedEvent.class);
        var service = mock(FeedbackService.class);
        var consumer = new AnalysisEventConsumer(mock(FeedbackRepository.class), service);
        assertThrows(AmqpRejectAndDontRequeueException.class, () -> consumer.receive(event));
        verifyNoInteractions(service);
    }
}
