package tn.esprit.edetech.simulationservice.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.edetech.simulationservice.entities.SimulationTurn;
import tn.esprit.edetech.simulationservice.entities.TurnRole;

import java.util.List;

public interface SimulationTurnRepository extends JpaRepository<SimulationTurn, Long> {

    long countBySessionId(Long sessionId);

    List<SimulationTurn> findBySessionIdAndRoleOrderByTurnOrderAsc(Long sessionId, TurnRole role);
}