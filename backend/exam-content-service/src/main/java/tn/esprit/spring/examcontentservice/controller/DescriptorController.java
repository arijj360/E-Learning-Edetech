package tn.esprit.spring.examcontentservice.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import tn.esprit.spring.examcontentservice.dto.DescriptorRequest;
import tn.esprit.spring.examcontentservice.dto.DescriptorResponse;
import tn.esprit.spring.examcontentservice.service.DescriptorService;

import java.util.List;

@RestController
@RequestMapping("/api/descriptors")
@RequiredArgsConstructor
@Tag(name = "Descripteurs", description = "Gestion des descripteurs des grilles")
public class DescriptorController {

    private final DescriptorService descriptorService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Creer un descripteur dans une grille")
    public DescriptorResponse create(@Valid @RequestBody DescriptorRequest request) {
        return descriptorService.create(request);
    }

    @GetMapping
    @Operation(summary = "Lister les descripteurs (filtre facultatif : gridId)")
    public List<DescriptorResponse> findAll(@RequestParam(required = false) Long gridId) {
        return descriptorService.findAll(gridId);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter un descripteur")
    public DescriptorResponse findById(@PathVariable Long id) {
        return descriptorService.findById(id);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier un descripteur")
    public DescriptorResponse update(@PathVariable Long id, @Valid @RequestBody DescriptorRequest request) {
        return descriptorService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer un descripteur")
    public void delete(@PathVariable Long id) {
        descriptorService.delete(id);
    }
}
