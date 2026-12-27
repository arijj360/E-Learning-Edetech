package tn.esprit.edetech.feedbackservice.services;

import tn.esprit.edetech.feedbackservice.dto.FeedbackRequestDto;
import tn.esprit.edetech.feedbackservice.dto.FeedbackResponseDto;
import tn.esprit.edetech.feedbackservice.dto.FeedbackWithProgressDto;
import tn.esprit.edetech.feedbackservice.messaging.FeedbackCreatedEvent;

import java.util.List;

public interface FeedbackService {

    String hello();

    FeedbackWithProgressDto createFeedback(FeedbackRequestDto request);

    List<FeedbackResponseDto> getAllFeedbacks();

    List<FeedbackResponseDto> getFeedbacksByUserId(Long userId);

    FeedbackWithProgressDto getLatestFeedbackWithProgress(Long userId);

    /**
     * Synchronous deletion of all feedbacks of a user (called by user-progress-service
     * when the user is deleted, and reused by the asynchronous user.deleted consumer).
     * @return number of deleted feedbacks
     */
    int deleteFeedbacksByUserId(Long userId);
}
