package tn.esprit.edetech.simulationservice.feignclients;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import tn.esprit.edetech.simulationservice.dto.UserDto;

@FeignClient(name = "USER-PROGRESS-SERVICE", configuration = ExamFeignConfig.class)
public interface UserProgressClient {

    @GetMapping("/api/users/{userId}")
    UserDto getUser(@PathVariable("userId") String userId);
}
