package tn.esprit.edetech.feedbackservice.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import tn.esprit.edetech.feedbackservice.entities.FeedbackStatus;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class FeedbackResponseDto {
    private Long id;
    private Long recordingId;
    private Long userId;
    private String userFullName;
    private String targetLevel;
    private String overallSummary;
    private Double grammarScore;
    private Double lexiconScore;
    private Double intonationScore;
    private String estimatedLevel;
    private FeedbackStatus status;
    private LocalDateTime createdAt;
}
