package tn.esprit.edetech.simulationservice.feignclients;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import tn.esprit.edetech.simulationservice.dto.RecordingDto;

@FeignClient(name = "RECORD-SERVICE")
public interface RecordingClient {

    @GetMapping("/api/recordings/{id}")
    RecordingDto getRecording(@PathVariable("id") Long id);
}