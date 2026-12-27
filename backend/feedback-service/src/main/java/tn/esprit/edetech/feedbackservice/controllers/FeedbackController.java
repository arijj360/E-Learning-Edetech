package tn.esprit.edetech.feedbackservice.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.esprit.edetech.feedbackservice.dto.FeedbackRequestDto;
import tn.esprit.edetech.feedbackservice.dto.FeedbackResponseDto;
import tn.esprit.edetech.feedbackservice.dto.FeedbackWithProgressDto;
import tn.esprit.edetech.feedbackservice.services.FeedbackService;

import java.util.List;

@RestController
@RequestMapping("/api/feedbacks")
@RequiredArgsConstructor
@Tag(name = "Feedback", description = "Feedback service endpoints")
public class FeedbackController {

    private final FeedbackService feedbackService;

    @Operation(summary = "Hello endpoint to check that the service is running")
    @GetMapping("/hello")
    public String hello() {
        return feedbackService.hello();
    }

    @Operation(
            summary = "Create feedback and sync user progress",
            description = "Verifies the user in user-progress-service, saves the feedback, and updates user progress via DTO.")
    @PostMapping
    public ResponseEntity<FeedbackWithProgressDto> createFeedback(@Valid @RequestBody FeedbackRequestDto request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(feedbackService.createFeedback(request));
    }

    @Operation(summary = "Get all feedbacks", description = "Returns all feedbacks enriched with user details from user-progress-service.")
    @GetMapping
    public ResponseEntity<List<FeedbackResponseDto>> getAllFeedbacks() {
        return ResponseEntity.ok(feedbackService.getAllFeedbacks());
    }

    @Operation(summary = "Get feedbacks by user ID", description = "Returns all feedbacks for a user.")
    @GetMapping("/user/{userId}")
    public ResponseEntity<List<FeedbackResponseDto>> getFeedbacksByUserId(@PathVariable Long userId) {
        return ResponseEntity.ok(feedbackService.getFeedbacksByUserId(userId));
    }

    @Operation(
            summary = "Get latest feedback with user progress",
            description = "Fetches the user's latest feedback along with their current progress from user-progress-service.")
    @GetMapping("/user/{userId}/with-progress")
    public ResponseEntity<FeedbackWithProgressDto> getLatestFeedbackWithProgress(@PathVariable Long userId) {
        return ResponseEntity.ok(feedbackService.getLatestFeedbackWithProgress(userId));
    }

    @Operation(
            summary = "Delete all feedbacks of a user (synchronous relation)",
            description = "Called by user-progress-service when a user is deleted, so the feedback side of the relation is cleaned immediately.")
    @DeleteMapping("/user/{userId}")
    public ResponseEntity<Void> deleteFeedbacksByUserId(@PathVariable Long userId) {
        feedbackService.deleteFeedbacksByUserId(userId);
        return ResponseEntity.noContent().build();
    }
}
