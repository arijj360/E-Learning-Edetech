package tn.esprit.edetech.simulationservice.clients;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import tn.esprit.edetech.simulationservice.dto.CertificationDTO;

import java.util.List;

@FeignClient(name = "certification-service", path = "/api/certifications")
public interface CertificationClient {

    @GetMapping("/{id}")
    CertificationDTO getById(@PathVariable("id") Long id);

    @GetMapping
    List<CertificationDTO> getAll();
}