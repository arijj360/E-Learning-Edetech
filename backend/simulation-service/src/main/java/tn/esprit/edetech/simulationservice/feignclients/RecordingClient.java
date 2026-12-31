package tn.esprit.edetech.simulationservice.feignclients;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import tn.esprit.edetech.simulationservice.dto.RecordingDto;
import tn.esprit.edetech.simulationservice.dto.TranscriptDto;

@FeignClient(name = "RECORD-SERVICE", configuration = ExamFeignConfig.class)
public interface RecordingClient {

    // Récupérer les informations de l'enregistrement
    @GetMapping("/api/recordings/{id}")
    RecordingDto getRecording(
            @PathVariable("id") Long id
    );

    // Récupérer la transcription Vosk
    @GetMapping("/api/recordings/{id}/transcript")
    TranscriptDto getTranscript(
            @PathVariable("id") Long id
    );
}