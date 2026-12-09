package tn.esprit.edetech.simulationservice.feignclients;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import tn.esprit.edetech.simulationservice.dto.TopicDto;

@FeignClient(name = "EXAM-CONTENT-SERVICE")
public interface ExamContentClient {

    @GetMapping("/api/topics/random")
    TopicDto getRandomTopic(@RequestParam("level") String level,
                            @RequestParam("language") String language);

    @GetMapping("/api/topics/{id}")
    TopicDto getTopic(@PathVariable("id") Long id);
}