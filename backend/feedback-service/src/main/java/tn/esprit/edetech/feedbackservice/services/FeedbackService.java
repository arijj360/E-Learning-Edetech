package tn.esprit.edetech.feedbackservice.services;

import tn.esprit.edetech.feedbackservice.dto.FeedbackRequest;
import tn.esprit.edetech.feedbackservice.dto.FeedbackResponse;
import tn.esprit.edetech.feedbackservice.dto.TrainerCommentRequest;
import tn.esprit.edetech.feedbackservice.dto.UserSummaryDto;
import tn.esprit.edetech.feedbackservice.dto.ValidateFeedbackRequest;

import java.util.List;

/**
 * Service métier de gestion des feedbacks pédagogiques.
 */
public interface FeedbackService {

    String hello();

    List<FeedbackResponse> getAllFeedbacks();

    FeedbackResponse getFeedbackById(Long id);

    FeedbackResponse getFeedbackByRecordingId(Long recordingId);

    List<FeedbackResponse> getFeedbacksByUserId(Long userId);

    UserSummaryDto getLearnerProfile(Long userId);

    FeedbackResponse createFeedback(FeedbackRequest request);

    FeedbackResponse updateFeedback(Long id, FeedbackRequest request);

    void deleteFeedback(Long id);

    void deleteFeedbacksByUserId(Long userId);

    FeedbackResponse validateFeedback(Long id, ValidateFeedbackRequest request);

    FeedbackResponse addTrainerComment(Long id, TrainerCommentRequest request);
}
