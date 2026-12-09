package tn.esprit.edetech.simulationservice.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.edetech.simulationservice.entities.SimulationTurn;

public interface SimulationTurnRepository extends JpaRepository<SimulationTurn, Long> {

    long countBySessionId(Long sessionId);
}