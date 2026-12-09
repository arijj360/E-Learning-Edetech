package esprit.tn.certificationservice.clients;

import esprit.tn.certificationservice.dto.ProgressDTO;
import esprit.tn.certificationservice.dto.UserDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "user-progress-service", path = "/api")
public interface UserProgressClient {

    @GetMapping("/users/{id}")
    UserDTO getUser(@PathVariable("id") Long id);

    @GetMapping("/progress/user/{userId}")
    ProgressDTO getProgress(@PathVariable("userId") Long userId);
}