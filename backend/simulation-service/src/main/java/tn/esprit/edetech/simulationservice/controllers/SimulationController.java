package tn.esprit.edetech.simulationservice.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tn.esprit.edetech.simulationservice.dto.SimulationResponse;
import tn.esprit.edetech.simulationservice.dto.StartSimulationRequest;
import tn.esprit.edetech.simulationservice.services.SimulationService;

@RestController
@RequestMapping("/api/simulations")
@RequiredArgsConstructor
@Tag(name = "Simulation", description = "Simulation service endpoints")
public class SimulationController {

    private final SimulationService simulationService;

    @Operation(summary = "Hello endpoint to check that the service is running")
    @GetMapping("/hello")
    public String hello() {
        return simulationService.hello();
    }

    @Operation(summary = "Demarrer une simulation (sujet et grille recuperes depuis exam-content-service)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SimulationResponse start(@Valid @RequestBody StartSimulationRequest request) {
        return simulationService.start(request);
    }
}