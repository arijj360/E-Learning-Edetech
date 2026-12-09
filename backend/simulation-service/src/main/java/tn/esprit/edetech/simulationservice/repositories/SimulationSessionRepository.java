package tn.esprit.edetech.simulationservice.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.edetech.simulationservice.entities.SimulationSession;

import java.util.List;

public interface SimulationSessionRepository extends JpaRepository<SimulationSession, Long> {

    List<SimulationSession> findByUserKeycloakId(String userKeycloakId);
}