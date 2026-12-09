package tn.esprit.spring.examcontentservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CriterionRequest(
        @NotBlank @Size(max = 255) String name,
        @Size(max = 1000) String description) {
}
