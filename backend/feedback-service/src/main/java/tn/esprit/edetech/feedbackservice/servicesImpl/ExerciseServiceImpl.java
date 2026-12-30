package tn.esprit.edetech.feedbackservice.servicesImpl;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.edetech.feedbackservice.dto.ExerciseRequest;
import tn.esprit.edetech.feedbackservice.dto.ExerciseResponse;
import tn.esprit.edetech.feedbackservice.entities.Exercise;
import tn.esprit.edetech.feedbackservice.entities.Feedback;
import tn.esprit.edetech.feedbackservice.exceptions.ResourceNotFoundException;
import tn.esprit.edetech.feedbackservice.repositories.ExerciseRepository;
import tn.esprit.edetech.feedbackservice.repositories.FeedbackRepository;
import tn.esprit.edetech.feedbackservice.services.ExerciseService;

import java.util.List;

/**
 * Implémentation du service de gestion des exercices de remédiation.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class ExerciseServiceImpl implements ExerciseService {

    private final ExerciseRepository exerciseRepository;
    private final FeedbackRepository feedbackRepository;

    @Override
    @Transactional(readOnly = true)
    public List<ExerciseResponse> getAllExercises() {
        return exerciseRepository.findAll().stream()
                .map(ExerciseResponse::fromEntity)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ExerciseResponse> getRecommendedExercises(Long userId) {
        List<Exercise> pending = exerciseRepository.findByUserIdAndCompletedFalse(userId);
        List<Exercise> exercises = pending.isEmpty() ? exerciseRepository.findByUserId(userId) : pending;
        return exercises.stream().map(ExerciseResponse::fromEntity).toList();
    }

    @Override
    public ExerciseResponse addExerciseToFeedback(Long feedbackId, ExerciseRequest request) {
        Feedback feedback = feedbackRepository.findById(feedbackId)
                .orElseThrow(() -> new ResourceNotFoundException("Feedback introuvable avec id=" + feedbackId));

        Exercise exercise = new Exercise();
        exercise.setUserId(request.userId() != null ? request.userId() : feedback.getUserId());
        exercise.setTitle(request.title());
        exercise.setTargetCriterion(request.targetCriterion());
        exercise.setTargetLevel(request.targetLevel());
        exercise.setInstructions(request.instructions());
        exercise.setCompleted(Boolean.TRUE.equals(request.completed()));
        exercise.setFeedback(feedback);

        return ExerciseResponse.fromEntity(exerciseRepository.save(exercise));
    }

    @Override
    public ExerciseResponse markCompleted(Long id, boolean completed) {
        Exercise exercise = exerciseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Exercice introuvable avec id=" + id));
        exercise.setCompleted(completed);
        return ExerciseResponse.fromEntity(exerciseRepository.save(exercise));
    }

    @Override
    public void deleteExercise(Long id) {
        Exercise exercise = exerciseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Exercice introuvable avec id=" + id));
        exerciseRepository.delete(exercise);
    }
}
