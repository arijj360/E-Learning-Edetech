package tn.esprit.edetech.simulationservice.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import tn.esprit.edetech.simulationservice.services.SimulationManagementService;
import tn.esprit.edetech.simulationservice.services.SimulationManagementService.TopicChange;
import tn.esprit.edetech.simulationservice.services.SimulationManagementService.TurnView;
import java.util.List;

@RestController
@RequestMapping("/api/simulations")
public class SimulationManagementController {
    private final SimulationManagementService service;

    public SimulationManagementController(SimulationManagementService service) {
        this.service = service;
    }

    @Operation(summary = "Lister les tours dans leur ordre de passage")
    @ApiResponse(responseCode = "200", description = "Liste ordonnee, eventuellement vide")
    @ApiResponse(responseCode = "404", description = "Simulation introuvable")
    @GetMapping("/{id}/turns")
    public List<TurnView> listSimulationTurns(@PathVariable("id") Long id) {
        return service.turns(id);
    }

    @Operation(summary = "Changer le sujet avant la premiere reponse")
    @ApiResponse(responseCode = "204", description = "Sujet mis a jour")
    @ApiResponse(responseCode = "400", description = "Corps ou topicId invalide")
    @ApiResponse(responseCode = "404", description = "Simulation ou sujet introuvable")
    @ApiResponse(responseCode = "409", description = "Simulation non modifiable")
    @ApiResponse(responseCode = "502", description = "Sujet recu invalide")
    @ApiResponse(responseCode = "503", description = "Exam Content indisponible")
    @PatchMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changeSimulationTopic(@PathVariable("id") Long id,
                                      @RequestBody TopicChange request) {
        service.changeTopic(id, request);
    }

    @Operation(summary = "Supprimer une simulation vide avant son demarrage")
    @ApiResponse(responseCode = "204", description = "Simulation supprimee")
    @ApiResponse(responseCode = "404", description = "Simulation introuvable")
    @ApiResponse(responseCode = "409", description = "Simulation protegee")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteEmptySimulation(@PathVariable("id") Long id) {
        service.deleteEmpty(id);
    }
}
