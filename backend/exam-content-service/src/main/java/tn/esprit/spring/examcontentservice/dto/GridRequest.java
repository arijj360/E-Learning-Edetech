package tn.esprit.spring.examcontentservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import tn.esprit.spring.examcontentservice.entity.CEFRLevel;

import java.util.Set;

/** criterionIds est facultatif : null = ne pas modifier les criteres (en mise a jour). */
public record GridRequest(
        @NotBlank @Size(max = 255) String name,
        @NotNull CEFRLevel level,
        @NotBlank @Size(max = 50) String language,
        Set<Long> criterionIds) {
}
