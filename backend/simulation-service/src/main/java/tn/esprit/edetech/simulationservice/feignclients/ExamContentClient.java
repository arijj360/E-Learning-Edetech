package tn.esprit.edetech.simulationservice.feignclients;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import tn.esprit.edetech.simulationservice.dto.TopicDto;
import tn.esprit.edetech.simulationservice.dto.GridDTO;

@FeignClient(name = "EXAM-CONTENT-SERVICE", configuration = ExamFeignConfig.class)
public interface ExamContentClient {

    @GetMapping("/api/topics/random")
    TopicDto getRandomTopic(@RequestParam("level") String level,
                            @RequestParam("lang") String language);

    @GetMapping("/api/grids/{level}")
    GridDTO getGrid(@PathVariable("level") String level, @RequestParam("lang") String language);

    @GetMapping("/api/topics/{id}")
    TopicDto getTopic(@PathVariable("id") Long id);
}