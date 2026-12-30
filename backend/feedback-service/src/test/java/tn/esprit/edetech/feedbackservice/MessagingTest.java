package tn.esprit.edetech.feedbackservice;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.AmqpConnectException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import tn.esprit.edetech.feedbackservice.config.RabbitMQConfig;
import tn.esprit.edetech.feedbackservice.dto.analysis.AnalysisCompletedEvent;
import tn.esprit.edetech.feedbackservice.entities.Feedback;
import tn.esprit.edetech.feedbackservice.entities.FeedbackStatus;
import tn.esprit.edetech.feedbackservice.messaging.AnalysisEventConsumer;
import tn.esprit.edetech.feedbackservice.messaging.FeedbackCreatedEvent;
import tn.esprit.edetech.feedbackservice.messaging.FeedbackEventPublisher;
import tn.esprit.edetech.feedbackservice.messaging.FeedbackValidatedEvent;
import tn.esprit.edetech.feedbackservice.messaging.UserDeletedEvent;
import tn.esprit.edetech.feedbackservice.messaging.UserDeletedEventConsumer;
import tn.esprit.edetech.feedbackservice.repositories.FeedbackRepository;
import tn.esprit.edetech.feedbackservice.services.FeedbackService;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MessagingTest {

    @Mock
    private FeedbackRepository feedbackRepository;

    @Mock
    private FeedbackService feedbackService;

    @Mock
    private RabbitTemplate rabbitTemplate;

    @InjectMocks
    private AnalysisEventConsumer analysisEventConsumer;

    @InjectMocks
    private UserDeletedEventConsumer userDeletedEventConsumer;

    @InjectMocks
    private FeedbackEventPublisher feedbackEventPublisher;

    @Test
    void analysisEventConsumer_generatesFeedbackWhenNotAlreadyPresent() {
        when(feedbackRepository.existsByRecordingId(100L)).thenReturn(false);

        analysisEventConsumer.handleAnalysisCompleted(new AnalysisCompletedEvent(1L, 100L, 5L, "COMPLETED"));

        verify(feedbackService).generateFeedbackFromAnalysis(100L, 5L);
    }

    @Test
    void analysisEventConsumer_isIdempotentWhenFeedbackAlreadyExists() {
        when(feedbackRepository.existsByRecordingId(100L)).thenReturn(true);

        analysisEventConsumer.handleAnalysisCompleted(new AnalysisCompletedEvent(1L, 100L, 5L, "COMPLETED"));

        verify(feedbackService, never()).generateFeedbackFromAnalysis(any(), any());
    }

    @Test
    void userDeletedEventConsumer_deletesFeedbacksByUserId() {
        userDeletedEventConsumer.handleUserDeleted(new UserDeletedEvent(77L));

        verify(feedbackService).deleteFeedbacksByUserId(77L);
    }

    @Test
    void feedbackEventPublisher_publishesCreatedAndValidatedEvents() {
        Feedback feedback = new Feedback();
        feedback.setId(10L);
        feedback.setRecordingId(20L);
        feedback.setUserId(30L);
        feedback.setGrammarScore(15.0);
        feedback.setLexiconScore(14.0);
        feedback.setIntonationScore(16.0);
        feedback.setEstimatedLevel("C1");
        feedback.setStatus(FeedbackStatus.VALIDATED);

        feedbackEventPublisher.publishFeedbackCreated(feedback);

        ArgumentCaptor<FeedbackCreatedEvent> createdCaptor = ArgumentCaptor.forClass(FeedbackCreatedEvent.class);
        verify(rabbitTemplate).convertAndSend(
                eq(RabbitMQConfig.EDETECH_EXCHANGE),
                eq(RabbitMQConfig.FEEDBACK_CREATED_ROUTING_KEY),
                createdCaptor.capture());
        assertEquals(10L, createdCaptor.getValue().feedbackId());
        assertEquals(15.0, createdCaptor.getValue().averageScore());

        feedbackEventPublisher.publishFeedbackValidated(feedback);

        ArgumentCaptor<FeedbackValidatedEvent> validatedCaptor = ArgumentCaptor.forClass(FeedbackValidatedEvent.class);
        verify(rabbitTemplate).convertAndSend(
                eq(RabbitMQConfig.ORAL_PLATFORM_EXCHANGE),
                eq(RabbitMQConfig.FEEDBACK_VALIDATED_ROUTING_KEY),
                validatedCaptor.capture());
        assertEquals("VALIDATED", validatedCaptor.getValue().status());
    }

    @Test
    void feedbackEventPublisher_doesNotFailWhenBrokerIsDown() {
        Feedback feedback = new Feedback();
        feedback.setId(11L);
        feedback.setUserId(31L);
        doThrow(new AmqpConnectException(new RuntimeException("broker down")))
                .when(rabbitTemplate).convertAndSend(any(String.class), any(String.class), any(Object.class));

        assertDoesNotThrow(() -> feedbackEventPublisher.publishFeedbackCreated(feedback));
    }
}
