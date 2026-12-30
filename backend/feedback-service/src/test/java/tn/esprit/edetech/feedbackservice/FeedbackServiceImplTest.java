package tn.esprit.edetech.feedbackservice;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tn.esprit.edetech.feedbackservice.clients.UserProgressClient;
import tn.esprit.edetech.feedbackservice.dto.FeedbackRequest;
import tn.esprit.edetech.feedbackservice.dto.FeedbackResponse;
import tn.esprit.edetech.feedbackservice.dto.UserSummaryDto;
import tn.esprit.edetech.feedbackservice.dto.ValidateFeedbackRequest;
import tn.esprit.edetech.feedbackservice.entities.Feedback;
import tn.esprit.edetech.feedbackservice.entities.FeedbackStatus;
import tn.esprit.edetech.feedbackservice.exceptions.ResourceNotFoundException;
import tn.esprit.edetech.feedbackservice.exceptions.ServiceUnavailableException;
import tn.esprit.edetech.feedbackservice.messaging.FeedbackEventPublisher;
import tn.esprit.edetech.feedbackservice.repositories.FeedbackRepository;
import tn.esprit.edetech.feedbackservice.servicesImpl.FeedbackServiceImpl;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FeedbackServiceImplTest {

    @Mock
    private FeedbackRepository feedbackRepository;

    @Mock
    private FeedbackEventPublisher feedbackEventPublisher;

    @Mock
    private UserProgressClient userProgressClient;

    @InjectMocks
    private FeedbackServiceImpl feedbackService;

    @Test
    void hello_returnsServiceGreeting() {
        assertEquals("hello service feedback", feedbackService.hello());
    }

    @Test
    void getFeedbackById_returnsDtoWhenFound() {
        Feedback existing = new Feedback();
        existing.setId(1L);
        existing.setRecordingId(10L);
        existing.setUserId(5L);
        existing.setEstimatedLevel("B2");
        existing.setStatus(FeedbackStatus.AUTO_GENERATED);

        when(feedbackRepository.findById(1L)).thenReturn(Optional.of(existing));

        FeedbackResponse response = feedbackService.getFeedbackById(1L);

        assertEquals(1L, response.id());
        assertEquals("B2", response.estimatedLevel());
    }

    @Test
    void getFeedbackById_throwsNotFoundWhenMissing() {
        when(feedbackRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> feedbackService.getFeedbackById(99L));
    }

    @Test
    void validateFeedback_adjustsScoresAndCreatesTrainerReview() {
        Feedback existing = new Feedback();
        existing.setId(3L);
        existing.setRecordingId(15L);
        existing.setUserId(4L);
        existing.setGrammarScore(12.0);
        existing.setLexiconScore(13.0);
        existing.setStatus(FeedbackStatus.AUTO_GENERATED);

        when(feedbackRepository.findById(3L)).thenReturn(Optional.of(existing));
        when(feedbackRepository.save(any(Feedback.class))).thenAnswer(inv -> inv.getArgument(0));

        FeedbackResponse updated = feedbackService.validateFeedback(
                3L, new ValidateFeedbackRequest(99L, "Bon progrès", 14.5, null, true));

        assertEquals(FeedbackStatus.ADJUSTED, updated.status());
        assertEquals(14.5, updated.grammarScore());
        assertEquals(1, updated.trainerReviews().size());
        verify(feedbackEventPublisher).publishFeedbackValidated(any(Feedback.class));
    }

    @Test
    void deleteFeedbacksByUserId_deletesAllUserFeedbacks() {
        feedbackService.deleteFeedbacksByUserId(42L);
        verify(feedbackRepository).deleteByUserId(42L);
    }

    @Test
    void createFeedback_persistsEntityAndPublishesEvent() {
        FeedbackRequest request = new FeedbackRequest(
                20L, 8L, "Synthèse", 14.0, 15.0, 13.5, "B2", List.of(), List.of());

        when(feedbackRepository.existsByRecordingId(20L)).thenReturn(false);
        when(feedbackRepository.save(any(Feedback.class))).thenAnswer(inv -> {
            Feedback f = inv.getArgument(0);
            f.setId(10L);
            return f;
        });

        FeedbackResponse response = feedbackService.createFeedback(request);

        assertEquals(10L, response.id());
        assertEquals("B2", response.estimatedLevel());
        verify(feedbackEventPublisher).publishFeedbackCreated(any(Feedback.class));
    }

    @Test
    void getLearnerProfile_returnsUserFromOpenFeignWhenAvailable() {
        UserSummaryDto user = new UserSummaryDto(
                5L, "Salim", "Ben", "salim@esprit.tn", "APPRENANT", "B2", true, null);
        when(userProgressClient.getUserById(5L)).thenReturn(user);

        UserSummaryDto result = feedbackService.getLearnerProfile(5L);

        assertEquals("Salim", result.firstName());
        assertEquals("B2", result.targetLevel());
        verify(userProgressClient).getUserById(5L);
    }

    @Test
    void getLearnerProfile_throwsServiceUnavailableWhenFallbackTriggered() {
        when(userProgressClient.getUserById(5L))
                .thenReturn(UserSummaryDto.unavailable(5L, "circuit open"));

        assertThrows(ServiceUnavailableException.class, () -> feedbackService.getLearnerProfile(5L));
    }
}
