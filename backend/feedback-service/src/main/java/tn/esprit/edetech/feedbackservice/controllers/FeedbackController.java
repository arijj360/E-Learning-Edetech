package tn.esprit.edetech.feedbackservice.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tn.esprit.edetech.feedbackservice.dto.FeedbackRequest;
import tn.esprit.edetech.feedbackservice.dto.FeedbackResponse;
import tn.esprit.edetech.feedbackservice.dto.TrainerCommentRequest;
import tn.esprit.edetech.feedbackservice.dto.ValidateFeedbackRequest;
import tn.esprit.edetech.feedbackservice.dto.analysis.AnalysisDto;
import tn.esprit.edetech.feedbackservice.services.FeedbackService;

import java.util.List;

/**
 * Contrôleur REST exposant le CRUD des feedbacks, la validation formateur
 * et la communication synchrone OpenFeign avec analysis-service.
 */
@RestController
@RequestMapping("/api/feedbacks")
@RequiredArgsConstructor
@Tag(name = "Feedback", description = "Gestion des feedbacks, révisions formateur et intégration analysis-service")
public class FeedbackController {

    private final FeedbackService feedbackService;

    @Operation(summary = "Hello endpoint to check that the service is running")
    @GetMapping("/hello")
    public String hello() {
        return feedbackService.hello();
    }

    @Operation(summary = "Tester la communication OpenFeign avec analysis-service")
    @ApiResponse(responseCode = "200", description = "Réponse reçue depuis analysis-service (ou fallback)")
    @GetMapping("/analysis/hello")
    public ResponseEntity<String> checkAnalysisService() {
        return ResponseEntity.ok(feedbackService.checkAnalysisServiceHealth());
    }

    @Operation(summary = "Récupérer les analyses d'un apprenant depuis analysis-service via OpenFeign")
    @GetMapping("/analysis/user/{userId}")
    public ResponseEntity<List<AnalysisDto>> getAnalysesFromAnalysisService(@PathVariable Long userId) {
        return ResponseEntity.ok(feedbackService.getAnalysesByUserIdFromAnalysisService(userId));
    }

    @Operation(summary = "Lister tous les feedbacks")
    @GetMapping
    public ResponseEntity<List<FeedbackResponse>> getAllFeedbacks() {
        return ResponseEntity.ok(feedbackService.getAllFeedbacks());
    }

    @Operation(summary = "Récupérer un feedback par son identifiant technique")
    @ApiResponse(responseCode = "200", description = "Feedback trouvé")
    @ApiResponse(responseCode = "404", description = "Feedback introuvable")
    @GetMapping("/id/{id}")
    public ResponseEntity<FeedbackResponse> getFeedbackById(@PathVariable Long id) {
        return ResponseEntity.ok(feedbackService.getFeedbackById(id));
    }

    @Operation(summary = "Feedback d'un enregistrement (enrichi via OpenFeign avec analysis-service)")
    @ApiResponse(responseCode = "200", description = "Feedback trouvé")
    @ApiResponse(responseCode = "404", description = "Feedback introuvable pour cet enregistrement")
    @GetMapping("/{recordingId}")
    public ResponseEntity<FeedbackResponse> getFeedbackByRecordingId(@PathVariable Long recordingId) {
        return ResponseEntity.ok(feedbackService.getFeedbackByRecordingId(recordingId));
    }

    @Operation(summary = "Historique des feedbacks d'un apprenant")
    @GetMapping("/user/{userId}")
    public ResponseEntity<List<FeedbackResponse>> getFeedbacksByUserId(@PathVariable Long userId) {
        return ResponseEntity.ok(feedbackService.getFeedbacksByUserId(userId));
    }

    @Operation(summary = "Créer un nouveau feedback (avec corrections et exercices)")
    @ApiResponse(responseCode = "201", description = "Feedback créé")
    @PostMapping
    public ResponseEntity<FeedbackResponse> createFeedback(@Valid @RequestBody FeedbackRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(feedbackService.createFeedback(request));
    }

    @Operation(summary = "Générer automatiquement un feedback à partir d'analysis-service (OpenFeign)")
    @ApiResponse(responseCode = "201", description = "Feedback généré et sauvegardé")
    @PostMapping("/generate/{recordingId}")
    public ResponseEntity<FeedbackResponse> generateFeedbackFromAnalysis(
            @PathVariable Long recordingId,
            @RequestParam(required = false) Long userId) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(feedbackService.generateFeedbackFromAnalysis(recordingId, userId));
    }

    @Operation(summary = "Mettre à jour un feedback existant")
    @PutMapping("/{id}")
    public ResponseEntity<FeedbackResponse> updateFeedback(
            @PathVariable Long id,
            @Valid @RequestBody FeedbackRequest request) {
        return ResponseEntity.ok(feedbackService.updateFeedback(id, request));
    }

    @Operation(summary = "Supprimer un feedback")
    @PreAuthorize("hasAnyRole('FORMATEUR', 'ADMIN', 'TRAINER', 'ETABLISSEMENT')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteFeedback(@PathVariable Long id) {
        feedbackService.deleteFeedback(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Supprimer tous les feedbacks d'un utilisateur")
    @PreAuthorize("hasAnyRole('FORMATEUR', 'ADMIN', 'TRAINER', 'ETABLISSEMENT')")
    @DeleteMapping("/user/{userId}")
    public ResponseEntity<Void> deleteFeedbacksByUserId(@PathVariable Long userId) {
        feedbackService.deleteFeedbacksByUserId(userId);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Valider ou ajuster l'évaluation (formateur)")
    @PreAuthorize("hasAnyRole('FORMATEUR', 'ADMIN', 'TRAINER', 'ETABLISSEMENT')")
    @PutMapping("/{id}/validate")
    public ResponseEntity<FeedbackResponse> validateFeedback(
            @PathVariable Long id,
            @Valid @RequestBody ValidateFeedbackRequest request) {
        return ResponseEntity.ok(feedbackService.validateFeedback(id, request));
    }

    @Operation(summary = "Ajouter un commentaire / avis du formateur")
    @PreAuthorize("hasAnyRole('FORMATEUR', 'ADMIN', 'TRAINER', 'ETABLISSEMENT')")
    @PostMapping({"/{id}/comments", "/{id}/reviews"})
    public ResponseEntity<FeedbackResponse> addTrainerComment(
            @PathVariable Long id,
            @Valid @RequestBody TrainerCommentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(feedbackService.addTrainerComment(id, request));
    }
}
