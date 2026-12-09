package tn.esprit.spring.examcontentservice.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import tn.esprit.spring.examcontentservice.dto.CriterionRequest;
import tn.esprit.spring.examcontentservice.dto.CriterionResponse;
import tn.esprit.spring.examcontentservice.service.CriterionService;

import java.util.List;

@RestController
@RequestMapping("/api/criteria")
@RequiredArgsConstructor
@Tag(name = "Criteres", description = "Gestion des criteres d'evaluation")
public class CriterionController {

    private final CriterionService criterionService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Creer un critere")
    public CriterionResponse create(@Valid @RequestBody CriterionRequest request) {
        return criterionService.create(request);
    }

    @GetMapping
    @Operation(summary = "Lister les criteres")
    public List<CriterionResponse> findAll() {
        return criterionService.findAll();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter un critere")
    public CriterionResponse findById(@PathVariable Long id) {
        return criterionService.findById(id);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier un critere")
    public CriterionResponse update(@PathVariable Long id, @Valid @RequestBody CriterionRequest request) {
        return criterionService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer un critere (il est retire des grilles qui l'utilisent)")
    public void delete(@PathVariable Long id) {
        criterionService.delete(id);
    }
}
