package tn.esprit.edetech.feedbackservice.services;

import tn.esprit.edetech.feedbackservice.dto.ExerciseRequest;
import tn.esprit.edetech.feedbackservice.dto.ExerciseResponse;

import java.util.List;

/**
 * Service de gestion des exercices de remédiation ciblés.
 */
public interface ExerciseService {

    List<ExerciseResponse> getAllExercises();

    List<ExerciseResponse> getRecommendedExercises(Long userId);

    ExerciseResponse addExerciseToFeedback(Long feedbackId, ExerciseRequest request);

    ExerciseResponse markCompleted(Long id, boolean completed);

    void deleteExercise(Long id);
}
