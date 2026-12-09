package esprit.tn.certificationservice.controller;

import esprit.tn.certificationservice.entities.Attestation;
import esprit.tn.certificationservice.iservices.IAttestationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/attestations")
@RequiredArgsConstructor
public class AttestationController {

    private final IAttestationService service;

    @PostMapping("/certification/{certificationId}")
    public ResponseEntity<Attestation> create(@PathVariable Long certificationId,
                                              @RequestBody Attestation a) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(certificationId, a));
    }

    @GetMapping
    public List<Attestation> getAll() { return service.getAll(); }

    @GetMapping("/{id}")
    public Attestation getById(@PathVariable Long id) { return service.getById(id); }

    @GetMapping("/reference/{reference}")
    public Attestation getByReference(@PathVariable String reference) { return service.getByReference(reference); }

    @GetMapping("/user/{userKeycloakId}")
    public List<Attestation> getByUser(@PathVariable String userKeycloakId) { return service.getByUser(userKeycloakId); }

    @GetMapping("/certification/{certificationId}")
    public List<Attestation> getByCertification(@PathVariable Long certificationId) {
        return service.getByCertification(certificationId);
    }

    @PutMapping("/{id}")
    public Attestation update(@PathVariable Long id, @RequestBody Attestation a) { return service.update(id, a); }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
