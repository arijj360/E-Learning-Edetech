package tn.esprit.edetech.feedbackservice.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.esprit.edetech.feedbackservice.dto.CorrectionRequest;
import tn.esprit.edetech.feedbackservice.dto.CorrectionResponse;
import tn.esprit.edetech.feedbackservice.services.CorrectionService;

import java.util.List;

/**
 * Contrôleur REST pour la gestion des corrections grammaticales, lexicales et de prononciation.
 */
@RestController
@RequestMapping("/api/corrections")
@RequiredArgsConstructor
@Tag(name = "Corrections", description = "Gestion des corrections linguistiques et reformulations")
public class CorrectionController {

    private final CorrectionService correctionService;

    @Operation(summary = "Lister les corrections d'un feedback")
    @GetMapping("/feedback/{feedbackId}")
    public ResponseEntity<List<CorrectionResponse>> getCorrectionsByFeedbackId(@PathVariable Long feedbackId) {
        return ResponseEntity.ok(correctionService.getCorrectionsByFeedbackId(feedbackId));
    }

    @Operation(summary = "Lister les erreurs récurrentes d'un apprenant")
    @GetMapping("/user/{userId}/recurrent")
    public ResponseEntity<List<CorrectionResponse>> getRecurrentCorrectionsByUserId(@PathVariable Long userId) {
        return ResponseEntity.ok(correctionService.getRecurrentCorrectionsByUserId(userId));
    }

    @Operation(summary = "Ajouter une correction à un feedback")
    @PostMapping("/feedback/{feedbackId}")
    public ResponseEntity<CorrectionResponse> addCorrectionToFeedback(
            @PathVariable Long feedbackId,
            @Valid @RequestBody CorrectionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(correctionService.addCorrectionToFeedback(feedbackId, request));
    }

    @Operation(summary = "Supprimer une correction")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteCorrection(@PathVariable Long id) {
        correctionService.deleteCorrection(id);
        return ResponseEntity.noContent().build();
    }
}
