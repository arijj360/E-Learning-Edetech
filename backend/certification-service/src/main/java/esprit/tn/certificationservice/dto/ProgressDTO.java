package esprit.tn.certificationservice.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** Miroir de ProgressResponse (user-progress-service). */
@Data @NoArgsConstructor @AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class ProgressDTO {
    private Long id;
    private Long userId;
    private String userFullName;
    private String currentLevel;
    private String targetLevel;
    private Double score;
    private Integer completedExercises;
    private LocalDateTime lastActivity;
}