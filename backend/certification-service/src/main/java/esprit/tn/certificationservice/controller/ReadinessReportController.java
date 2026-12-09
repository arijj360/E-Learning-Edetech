package esprit.tn.certificationservice.controller;

import esprit.tn.certificationservice.entities.ReadinessReport;
import esprit.tn.certificationservice.iservices.IReadinessReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/readiness-reports")
@RequiredArgsConstructor
public class ReadinessReportController {

    private final IReadinessReportService service;

    @PostMapping("/certification/{certificationId}")
    public ResponseEntity<ReadinessReport> create(@PathVariable Long certificationId,
                                                  @RequestBody ReadinessReport r) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(certificationId, r));
    }

    @GetMapping
    public List<ReadinessReport> getAll() { return service.getAll(); }

    @GetMapping("/{id}")
    public ReadinessReport getById(@PathVariable Long id) { return service.getById(id); }

    @GetMapping("/user/{userKeycloakId}")
    public List<ReadinessReport> getByUser(@PathVariable String userKeycloakId) { return service.getByUser(userKeycloakId); }

    @PutMapping("/{id}")
    public ReadinessReport update(@PathVariable Long id, @RequestBody ReadinessReport r) { return service.update(id, r); }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
