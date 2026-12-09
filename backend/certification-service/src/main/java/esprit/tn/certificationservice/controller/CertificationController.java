package esprit.tn.certificationservice.controller;

import esprit.tn.certificationservice.entities.Certification;
import esprit.tn.certificationservice.entities.CertificationLevel;
import esprit.tn.certificationservice.iservices.ICertificationLevelService;
import esprit.tn.certificationservice.iservices.ICertificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/certifications")
@RequiredArgsConstructor
public class CertificationController {

    private final ICertificationService certificationService;
    private final ICertificationLevelService levelService;

    // ----- Certification -----
    @PostMapping
    public ResponseEntity<Certification> create(@RequestBody Certification c) {
        return ResponseEntity.status(HttpStatus.CREATED).body(certificationService.create(c));
    }

    @GetMapping
    public List<Certification> getAll() { return certificationService.getAll(); }

    @GetMapping("/{id}")
    public Certification getById(@PathVariable Long id) { return certificationService.getById(id); }

    @GetMapping("/code/{code}")
    public Certification getByCode(@PathVariable String code) { return certificationService.getByCode(code); }

    @PutMapping("/{id}")
    public Certification update(@PathVariable Long id, @RequestBody Certification c) {
        return certificationService.update(id, c);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        certificationService.delete(id);
        return ResponseEntity.noContent().build();
    }

    // ----- Niveaux (routes imbriquées) -----
    @PostMapping("/{certId}/levels")
    public ResponseEntity<CertificationLevel> addLevel(@PathVariable Long certId,
                                                       @RequestBody CertificationLevel level) {
        return ResponseEntity.status(HttpStatus.CREATED).body(levelService.create(certId, level));
    }

    @GetMapping("/{certId}/levels")
    public List<CertificationLevel> getLevels(@PathVariable Long certId) {
        return levelService.getByCertification(certId);
    }

    @GetMapping("/levels/{levelId}")
    public CertificationLevel getLevel(@PathVariable Long levelId) {
        return levelService.getById(levelId);
    }

    @PutMapping("/levels/{levelId}")
    public CertificationLevel updateLevel(@PathVariable Long levelId,
                                          @RequestBody CertificationLevel level) {
        return levelService.update(levelId, level);
    }

    @DeleteMapping("/levels/{levelId}")
    public ResponseEntity<Void> deleteLevel(@PathVariable Long levelId) {
        levelService.delete(levelId);
        return ResponseEntity.noContent().build();
    }
}
