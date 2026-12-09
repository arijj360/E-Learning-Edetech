package esprit.tn.certificationservice.controller;

import esprit.tn.certificationservice.clients.UserProgressClient;
import esprit.tn.certificationservice.dto.ProgressDTO;
import esprit.tn.certificationservice.dto.UserDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/certifications/test")
@RequiredArgsConstructor
public class UserProgressTestController {

    private final UserProgressClient client;

    @GetMapping("/user/{id}")
    public UserDTO user(@PathVariable Long id) {
        return client.getUser(id);
    }

    @GetMapping("/progress/{userId}")
    public ProgressDTO progress(@PathVariable Long userId) {
        return client.getProgress(userId);
    }
}