package tn.esprit.edetech.simulationservice.controllers;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.edetech.simulationservice.dto.*;
import tn.esprit.edetech.simulationservice.feignclients.UserProgressClient;
import tn.esprit.edetech.simulationservice.services.SimulationService;

import java.util.List;

@RestController
@RequestMapping("/api/simulations")
@RequiredArgsConstructor
public class SimulationController {

    private final SimulationService simulationService;
    private final UserProgressClient userProgressClient;

    @GetMapping("/hello")
    public String hello() {
        return "Hello Simulation Service";
    }

    @GetMapping("/check-user/{userId}")
    public UserDto checkUser(@PathVariable String userId) {
        try {
            return userProgressClient.getUser(userId);
        } catch (feign.FeignException ex) {
            HttpStatus status = switch (ex.status()) {
                case 400 -> HttpStatus.BAD_REQUEST;
                case 401 -> HttpStatus.UNAUTHORIZED;
                case 403 -> HttpStatus.FORBIDDEN;
                case 404 -> HttpStatus.NOT_FOUND;
                case -1, 503, 504 -> HttpStatus.SERVICE_UNAVAILABLE;
                default -> HttpStatus.BAD_GATEWAY;
            };
            throw new org.springframework.web.server.ResponseStatusException(
                    status, "User Progress lookup failed", ex);
        }
    }

    @PostMapping
    public ResponseEntity<SimulationResponse> create(@RequestBody CreateSimulationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(simulationService.create(request));
    }

    @GetMapping("/{id}")
    public SimulationResponse getById(@PathVariable Long id) {
        return simulationService.getById(id);
    }

    @GetMapping
    public List<SimulationResponse> getByUser(@RequestParam String userId) {
        return simulationService.getByUser(userId);
    }

    @PostMapping("/{id}/turns")
    public TurnResponse submitAnswer(@PathVariable Long id, @RequestBody SubmitAnswerRequest request) {
        return simulationService.submitAnswer(id, request);
    }

    @PostMapping("/{id}/pause")
    public SimulationResponse pause(@PathVariable Long id) {
        return simulationService.pause(id);
    }

    @PostMapping("/{id}/resume")
    public SimulationResponse resume(@PathVariable Long id) {
        return simulationService.resume(id);
    }

    @PostMapping("/{id}/finish")
    public SimulationResponse finish(@PathVariable Long id) {
        return simulationService.finish(id);
    }
}