package tn.esprit.edetech.simulationservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import tn.esprit.edetech.simulationservice.config.FeignConfig;
import tn.esprit.edetech.simulationservice.dto.GridDTO;
import tn.esprit.edetech.simulationservice.dto.TopicDTO;
import tn.esprit.edetech.simulationservice.entities.CEFRLevel;

/** Appels synchrones vers exam-content-service (adresse resolue par Eureka). */
@FeignClient(name = "exam-content-service", configuration = FeignConfig.class)
public interface ExamContentClient {

    @GetMapping("/api/topics/random")
    TopicDTO getRandomTopic(@RequestParam("level") CEFRLevel level, @RequestParam("lang") String lang);

    @GetMapping("/api/grids/{level}")
    GridDTO getGrid(@PathVariable("level") CEFRLevel level, @RequestParam("lang") String lang);
}
