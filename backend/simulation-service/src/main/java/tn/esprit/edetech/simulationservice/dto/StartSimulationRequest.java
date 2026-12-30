package tn.esprit.edetech.simulationservice.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import tn.esprit.edetech.simulationservice.entities.CEFRLevel;

public record StartSimulationRequest(
        @NotNull @Schema(example = "B2") CEFRLevel level,
        @NotBlank @Schema(example = "EN") String language) {
}
