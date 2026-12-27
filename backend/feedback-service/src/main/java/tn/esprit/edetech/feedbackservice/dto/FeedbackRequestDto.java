package tn.esprit.edetech.feedbackservice.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class FeedbackRequestDto {

    private Long recordingId;

    @NotNull(message = "User ID is required")
    private Long userId;

    @NotBlank(message = "Overall summary is required")
    private String overallSummary;

    @DecimalMin("0.0")
    @DecimalMax("100.0")
    private Double grammarScore;

    @DecimalMin("0.0")
    @DecimalMax("100.0")
    private Double lexiconScore;

    @DecimalMin("0.0")
    @DecimalMax("100.0")
    private Double intonationScore;

    private String estimatedLevel;
}
