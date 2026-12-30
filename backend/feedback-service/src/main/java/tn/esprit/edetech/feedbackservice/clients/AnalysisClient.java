package tn.esprit.edetech.feedbackservice.clients;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import tn.esprit.edetech.feedbackservice.dto.analysis.AnalysisDto;

import java.util.List;

/**
 * Client déclaratif OpenFeign pour communiquer de façon synchrone avec analysis-service
 * via son nom logique enregistré dans Eureka (sans URL codée en dur).
 */
@FeignClient(
        name = "analysis-service",
        path = "/api/analyses",
        fallbackFactory = AnalysisClientFallbackFactory.class
)
public interface AnalysisClient {

    @GetMapping("/hello")
    String hello();

    @GetMapping("/{recordingId}")
    AnalysisDto getAnalysisByRecordingId(@PathVariable("recordingId") Long recordingId);

    @GetMapping("/user/{userId}")
    List<AnalysisDto> getAnalysesByUserId(@PathVariable("userId") Long userId);
}
