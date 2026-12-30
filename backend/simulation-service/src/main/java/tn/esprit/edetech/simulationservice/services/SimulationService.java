package tn.esprit.edetech.simulationservice.services;

import tn.esprit.edetech.simulationservice.dto.SimulationResponse;
import tn.esprit.edetech.simulationservice.dto.StartSimulationRequest;

public interface SimulationService {

    String hello();

    SimulationResponse start(StartSimulationRequest request);
}