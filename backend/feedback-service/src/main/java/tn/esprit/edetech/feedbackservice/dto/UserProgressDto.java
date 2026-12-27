package tn.esprit.edetech.feedbackservice.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserProgressDto {
    private Long id;
    private Long userId;
    private String userFullName;
    private String currentLevel;
    private String targetLevel;
    private Double score;
    private Integer completedExercises;
    private LocalDateTime lastActivity;
}
