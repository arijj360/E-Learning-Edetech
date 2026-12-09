package tn.esprit.edetech.simulationservice.services;

import tn.esprit.edetech.simulationservice.dto.*;

import java.util.List;

public interface SimulationService {

    SimulationResponse create(CreateSimulationRequest request);

    SimulationResponse getById(Long id);

    List<SimulationResponse> getByUser(String userId);

    TurnResponse submitAnswer(Long id, SubmitAnswerRequest request);

    SimulationResponse pause(Long id);

    SimulationResponse resume(Long id);

    SimulationResponse finish(Long id);
}