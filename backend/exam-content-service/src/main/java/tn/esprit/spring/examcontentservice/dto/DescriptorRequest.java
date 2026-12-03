package tn.esprit.spring.examcontentservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record DescriptorRequest(
        @NotBlank @Size(max = 2000) String text,
        @NotNull Long gridId,
        Long criterionId) {
}
