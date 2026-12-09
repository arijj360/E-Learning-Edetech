package tn.esprit.spring.examcontentservice.dto;

import jakarta.validation.constraints.*;
import tn.esprit.spring.examcontentservice.entity.CEFRLevel;
import tn.esprit.spring.examcontentservice.entity.ExamFormat;

public record TopicRequest(
        @NotBlank @Size(max = 255) String title,
        @NotBlank @Size(max = 2000) String prompt,
        @NotNull CEFRLevel level,
        @NotBlank @Size(max = 50) String language,
        @NotNull ExamFormat format,
        @Min(0) @Max(120) Integer preparationTimeMin) {
}
