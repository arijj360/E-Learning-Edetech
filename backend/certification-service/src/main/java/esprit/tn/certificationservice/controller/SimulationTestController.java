package esprit.tn.certificationservice.controller;

import esprit.tn.certificationservice.clients.SimulationClient;
import esprit.tn.certificationservice.dto.SimulationSessionDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/certifications/test")
@RequiredArgsConstructor
public class SimulationTestController {

    private final SimulationClient simulationClient;

    @GetMapping("/simulation/{id}")
    public SimulationSessionDTO test(@PathVariable Long id) {
        return simulationClient.getSession(id);
    }
}