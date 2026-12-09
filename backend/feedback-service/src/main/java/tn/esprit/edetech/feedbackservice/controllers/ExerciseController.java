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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tn.esprit.edetech.feedbackservice.dto.ExerciseRequest;
import tn.esprit.edetech.feedbackservice.dto.ExerciseResponse;
import tn.esprit.edetech.feedbackservice.services.ExerciseService;

import java.util.List;

/**
 * Contrôleur REST pour les exercices de remédiation ciblés.
 */
@RestController
@RequestMapping("/api/exercises")
@RequiredArgsConstructor
@Tag(name = "Exercises", description = "Gestion des exercices de remédiation ciblant les erreurs récurrentes")
public class ExerciseController {

    private final ExerciseService exerciseService;

    @Operation(summary = "Lister tous les exercices")
    @GetMapping
    public ResponseEntity<List<ExerciseResponse>> getAllExercises() {
        return ResponseEntity.ok(exerciseService.getAllExercises());
    }

    @Operation(summary = "Exercices recommandés ciblant les erreurs récurrentes d'un apprenant")
    @GetMapping("/recommended/{userId}")
    public ResponseEntity<List<ExerciseResponse>> getRecommendedExercises(@PathVariable Long userId) {
        return ResponseEntity.ok(exerciseService.getRecommendedExercises(userId));
    }

    @Operation(summary = "Ajouter un exercice à un feedback")
    @PostMapping("/feedback/{feedbackId}")
    public ResponseEntity<ExerciseResponse> addExerciseToFeedback(
            @PathVariable Long feedbackId,
            @Valid @RequestBody ExerciseRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(exerciseService.addExerciseToFeedback(feedbackId, request));
    }

    @Operation(summary = "Marquer un exercice comme complété ou non")
    @PutMapping("/{id}/complete")
    public ResponseEntity<ExerciseResponse> markCompleted(
            @PathVariable Long id,
            @RequestParam(defaultValue = "true") boolean completed) {
        return ResponseEntity.ok(exerciseService.markCompleted(id, completed));
    }

    @Operation(summary = "Supprimer un exercice")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteExercise(@PathVariable Long id) {
        exerciseService.deleteExercise(id);
        return ResponseEntity.noContent().build();
    }
}
