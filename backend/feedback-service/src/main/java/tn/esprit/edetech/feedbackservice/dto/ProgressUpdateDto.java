package tn.esprit.edetech.feedbackservice.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProgressUpdateDto {
    private Long userId;
    private String currentLevel;
    private Double score;
    private Integer completedExercises;
}
