package tn.esprit.edetech.simulationservice.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record TranscriptDto(
        Long id,
        Long recordingId,
        String text,
        Double confidence
) {
}