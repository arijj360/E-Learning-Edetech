package esprit.tn.certificationservice.clients;

import esprit.tn.certificationservice.dto.SimulationSessionDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * Appel synchrone vers simulation-service.
 * url vide => résolution via Eureka (nom du service). Renseigner clients.simulation.url pour un test en direct.
 */
@FeignClient(name = "simulation-service",
        url = "${clients.simulation.url:}",
        path = "/api/simulations")
public interface SimulationClient {

    @GetMapping("/{id}")
    SimulationSessionDTO getSession(@PathVariable("id") Long id);
}
