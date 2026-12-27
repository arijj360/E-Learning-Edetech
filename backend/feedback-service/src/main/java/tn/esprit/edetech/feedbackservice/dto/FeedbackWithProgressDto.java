package tn.esprit.edetech.feedbackservice.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class FeedbackWithProgressDto {
    private FeedbackResponseDto feedback;
    private UserProgressDto userProgress;
}
