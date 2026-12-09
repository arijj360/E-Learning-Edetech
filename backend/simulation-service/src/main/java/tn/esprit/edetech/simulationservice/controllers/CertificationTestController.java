package tn.esprit.edetech.simulationservice.controllers;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.esprit.edetech.simulationservice.clients.CertificationClient;
import tn.esprit.edetech.simulationservice.dto.CertificationDTO;

import java.util.List;

@RestController
@RequestMapping("/api/simulations/test")
@RequiredArgsConstructor
public class CertificationTestController {

    private final CertificationClient certificationClient;

    @GetMapping("/certification")
    public List<CertificationDTO> all() {
        return certificationClient.getAll();
    }

    @GetMapping("/certification/{id}")
    public CertificationDTO one(@PathVariable Long id) {
        return certificationClient.getById(id);
    }
}