package tn.esprit.spring.examcontentservice.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import tn.esprit.spring.examcontentservice.dto.GridDTO;
import tn.esprit.spring.examcontentservice.dto.GridRequest;
import tn.esprit.spring.examcontentservice.dto.GridResponse;
import tn.esprit.spring.examcontentservice.entity.CEFRLevel;
import tn.esprit.spring.examcontentservice.service.GridService;

import java.util.List;

@RestController
@RequestMapping("/api/grids")
@RequiredArgsConstructor
@Tag(name = "Grilles", description = "Gestion des grilles d'evaluation")
public class GridController {

    private final GridService gridService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Creer une grille (criterionIds facultatif)")
    public GridResponse create(@Valid @RequestBody GridRequest request) {
        return gridService.create(request);
    }

    @GetMapping
    @Operation(summary = "Lister les grilles (filtres facultatifs : niveau, langue)")
    public List<GridResponse> findAll(@RequestParam(required = false) CEFRLevel level,
                                      @RequestParam(required = false) String language) {
        return gridService.findAll(level, language);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter une grille avec ses criteres et descripteurs")
    public GridResponse findById(@PathVariable Long id) {
        return gridService.findById(id);
    }

    /** La regex (lettre + chiffre, ex. B2) et le parametre "lang" evitent le conflit avec GET /{id}. */
    @GetMapping(value = "/{level:[A-Za-z][0-9]}", params = "lang")
    @Operation(summary = "Grille d'un niveau en DTO (appele par simulation-service via Feign)")
    public GridDTO findByLevel(@PathVariable CEFRLevel level, @RequestParam String lang) {
        return gridService.findByLevelAndLanguage(level, lang);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier une grille (criterionIds absent = criteres inchanges)")
    public GridResponse update(@PathVariable Long id, @Valid @RequestBody GridRequest request) {
        return gridService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer une grille et ses descripteurs")
    public void delete(@PathVariable Long id) {
        gridService.delete(id);
    }

    @PostMapping("/{gridId}/criteria/{criterionId}")
    @Operation(summary = "Ajouter un critere a une grille")
    public GridResponse addCriterion(@PathVariable Long gridId, @PathVariable Long criterionId) {
        return gridService.addCriterion(gridId, criterionId);
    }

    @DeleteMapping("/{gridId}/criteria/{criterionId}")
    @Operation(summary = "Retirer un critere d'une grille")
    public GridResponse removeCriterion(@PathVariable Long gridId, @PathVariable Long criterionId) {
        return gridService.removeCriterion(gridId, criterionId);
    }
}
