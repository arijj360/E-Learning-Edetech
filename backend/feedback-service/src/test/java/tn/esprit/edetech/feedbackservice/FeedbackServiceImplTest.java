package tn.esprit.edetech.feedbackservice;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tn.esprit.edetech.feedbackservice.clients.AnalysisClient;
import tn.esprit.edetech.feedbackservice.dto.FeedbackRequest;
import tn.esprit.edetech.feedbackservice.dto.FeedbackResponse;
import tn.esprit.edetech.feedbackservice.dto.ValidateFeedbackRequest;
import tn.esprit.edetech.feedbackservice.dto.analysis.AnalysisDto;
import tn.esprit.edetech.feedbackservice.dto.analysis.CriterionScoreDto;
import tn.esprit.edetech.feedbackservice.dto.analysis.PauseDto;
import tn.esprit.edetech.feedbackservice.dto.analysis.WordResultDto;
import tn.esprit.edetech.feedbackservice.entities.Feedback;
import tn.esprit.edetech.feedbackservice.entities.FeedbackStatus;
import tn.esprit.edetech.feedbackservice.exceptions.ServiceUnavailableException;
import tn.esprit.edetech.feedbackservice.messaging.FeedbackEventPublisher;
import tn.esprit.edetech.feedbackservice.repositories.FeedbackRepository;
import tn.esprit.edetech.feedbackservice.servicesImpl.FeedbackServiceImpl;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FeedbackServiceImplTest {

    @Mock
    private FeedbackRepository feedbackRepository;

    @Mock
    private AnalysisClient analysisClient;

    @Mock
    private FeedbackEventPublisher feedbackEventPublisher;

    @InjectMocks
    private FeedbackServiceImpl feedbackService;

    @Test
    void checkAnalysisServiceHealth_delegatesToFeignClient() {
        when(analysisClient.hello()).thenReturn("hello service analysis");

        String result = feedbackService.checkAnalysisServiceHealth();

        assertEquals("hello service analysis", result);
        verify(analysisClient).hello();
    }

    @Test
    void generateFeedbackFromAnalysis_createsCorrectionsAndExercisesFromAnalysisDto() {
        AnalysisDto analysis = AnalysisDto.builder()
                .id("an-1")
                .recordingId(10L)
                .userId(5L)
                .date(LocalDateTime.now())
                .criterionScores(List.of(
                        new CriterionScoreDto("grammaire", 15.0),
                        new CriterionScoreDto("lexique", 14.0),
                        new CriterionScoreDto("intonation", 16.0)
                ))
                .mots(List.of(new WordResultDto("pronunciation", 1.2, 55.0, List.of())))
                .pauses(List.of(new PauseDto(3.0, 1200)))
                .available(true)
                .build();

        when(feedbackRepository.existsByRecordingId(10L)).thenReturn(false);
        when(analysisClient.getAnalysisByRecordingId(10L)).thenReturn(analysis);
        when(feedbackRepository.save(any(Feedback.class))).thenAnswer(inv -> {
            Feedback f = inv.getArgument(0);
            f.setId(1L);
            return f;
        });

        FeedbackResponse response = feedbackService.generateFeedbackFromAnalysis(10L, 5L);

        assertEquals(1L, response.id());
        assertEquals("C1", response.estimatedLevel());
        assertEquals(1, response.corrections().size());
        assertEquals(1, response.exercises().size());
        assertTrue(response.analysis().isAvailable());
        verify(feedbackEventPublisher).publishFeedbackCreated(any(Feedback.class));
    }

    @Test
    void generateFeedbackFromAnalysis_throwsServiceUnavailableWhenAnalysisServiceDown() {
        AnalysisDto fallback = AnalysisDto.unavailable(99L, null, "service indisponible");
        when(feedbackRepository.existsByRecordingId(99L)).thenReturn(false);
        when(analysisClient.getAnalysisByRecordingId(99L)).thenReturn(fallback);

        assertThrows(ServiceUnavailableException.class,
                () -> feedbackService.generateFeedbackFromAnalysis(99L, 7L));

        verify(feedbackRepository, never()).save(any(Feedback.class));
        verify(feedbackEventPublisher, never()).publishFeedbackCreated(any(Feedback.class));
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
    void createFeedback_persistsEntityAndReturnsDto() {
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
        assertEquals(20L, response.recordingId());
        assertEquals("B2", response.estimatedLevel());
    }
}
