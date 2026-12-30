package tn.esprit.edetech.feedbackservice.services;

import tn.esprit.edetech.feedbackservice.dto.FeedbackRequest;
import tn.esprit.edetech.feedbackservice.dto.FeedbackResponse;
import tn.esprit.edetech.feedbackservice.dto.TrainerCommentRequest;
import tn.esprit.edetech.feedbackservice.dto.ValidateFeedbackRequest;
import tn.esprit.edetech.feedbackservice.dto.analysis.AnalysisDto;

import java.util.List;

/**
 * Service métier de gestion des feedbacks pédagogiques et d'intégration avec analysis-service.
 */
public interface FeedbackService {

    String hello();

    String checkAnalysisServiceHealth();

    List<AnalysisDto> getAnalysesByUserIdFromAnalysisService(Long userId);

    List<FeedbackResponse> getAllFeedbacks();

    FeedbackResponse getFeedbackById(Long id);

    FeedbackResponse getFeedbackByRecordingId(Long recordingId);

    List<FeedbackResponse> getFeedbacksByUserId(Long userId);

    FeedbackResponse createFeedback(FeedbackRequest request);

    FeedbackResponse generateFeedbackFromAnalysis(Long recordingId, Long userId);

    FeedbackResponse updateFeedback(Long id, FeedbackRequest request);

    void deleteFeedback(Long id);

    void deleteFeedbacksByUserId(Long userId);

    FeedbackResponse validateFeedback(Long id, ValidateFeedbackRequest request);

    FeedbackResponse addTrainerComment(Long id, TrainerCommentRequest request);
}
