package tn.esprit.edetech.feedbackservice.servicesImpl;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import tn.esprit.edetech.feedbackservice.clients.UserProgressClient;
import tn.esprit.edetech.feedbackservice.dto.CorrectionRequest;
import tn.esprit.edetech.feedbackservice.dto.ExerciseRequest;
import tn.esprit.edetech.feedbackservice.dto.FeedbackRequest;
import tn.esprit.edetech.feedbackservice.dto.FeedbackResponse;
import tn.esprit.edetech.feedbackservice.dto.TrainerCommentRequest;
import tn.esprit.edetech.feedbackservice.dto.UserSummaryDto;
import tn.esprit.edetech.feedbackservice.dto.ValidateFeedbackRequest;
import tn.esprit.edetech.feedbackservice.entities.Correction;
import tn.esprit.edetech.feedbackservice.entities.Exercise;
import tn.esprit.edetech.feedbackservice.entities.Feedback;
import tn.esprit.edetech.feedbackservice.entities.FeedbackStatus;
import tn.esprit.edetech.feedbackservice.entities.TrainerReview;
import tn.esprit.edetech.feedbackservice.exceptions.DuplicateResourceException;
import tn.esprit.edetech.feedbackservice.exceptions.ResourceNotFoundException;
import tn.esprit.edetech.feedbackservice.exceptions.ServiceUnavailableException;
import tn.esprit.edetech.feedbackservice.messaging.FeedbackEventPublisher;
import tn.esprit.edetech.feedbackservice.repositories.FeedbackRepository;
import tn.esprit.edetech.feedbackservice.services.FeedbackService;

import java.util.List;

/**
 * Implémentation du service Feedback avec persistance JPA, OpenFeign et RabbitMQ.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class FeedbackServiceImpl implements FeedbackService {

    private final FeedbackRepository feedbackRepository;
    private final FeedbackEventPublisher feedbackEventPublisher;
    private final UserProgressClient userProgressClient;

    @Override
    public String hello() {
        return "hello service feedback";
    }

    @Override
    @Transactional(readOnly = true)
    public List<FeedbackResponse> getAllFeedbacks() {
        return feedbackRepository.findAll().stream()
                .map(FeedbackResponse::fromEntity)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public FeedbackResponse getFeedbackById(Long id) {
        Feedback feedback = findFeedbackOrThrow(id);
        return FeedbackResponse.fromEntity(feedback);
    }

    @Override
    @Transactional(readOnly = true)
    public FeedbackResponse getFeedbackByRecordingId(Long recordingId) {
        Feedback feedback = feedbackRepository.findByRecordingId(recordingId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Aucun feedback trouvé pour l'enregistrement id=" + recordingId));
        return FeedbackResponse.fromEntity(feedback);
    }

    @Override
    @Transactional(readOnly = true)
    public List<FeedbackResponse> getFeedbacksByUserId(Long userId) {
        return feedbackRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(FeedbackResponse::fromEntity)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public UserSummaryDto getLearnerProfile(Long userId) {
        UserSummaryDto user = userProgressClient.getUserById(userId);
        if (user == null || !user.available()) {
            String detail = user != null ? user.notice() : "réponse vide";
            throw new ServiceUnavailableException(
                    "Service user-progress-service indisponible : " + detail);
        }
        return user;
    }

    @Override
    public FeedbackResponse createFeedback(FeedbackRequest request) {
        if (feedbackRepository.existsByRecordingId(request.recordingId())) {
            throw new DuplicateResourceException(
                    "Un feedback existe déjà pour l'enregistrement id=" + request.recordingId());
        }
        Feedback feedback = new Feedback();
        applyRequestFields(feedback, request);
        Feedback saved = feedbackRepository.save(feedback);
        if (TransactionSynchronizationManager.isActualTransactionActive()
                && TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    feedbackEventPublisher.publishFeedbackCreated(saved);
                }
            });
        } else {
            feedbackEventPublisher.publishFeedbackCreated(saved);
        }
        return FeedbackResponse.fromEntity(saved);
    }

    @Override
    public FeedbackResponse updateFeedback(Long id, FeedbackRequest request) {
        Feedback feedback = findFeedbackOrThrow(id);
        feedback.getCorrections().clear();
        feedback.getExercises().clear();
        applyRequestFields(feedback, request);
        Feedback updated = feedbackRepository.save(feedback);
        return FeedbackResponse.fromEntity(updated);
    }

    @Override
    public void deleteFeedback(Long id) {
        Feedback feedback = findFeedbackOrThrow(id);
        feedbackRepository.delete(feedback);
    }

    @Override
    public void deleteFeedbacksByUserId(Long userId) {
        feedbackRepository.deleteByUserId(userId);
    }

    @Override
    public FeedbackResponse validateFeedback(Long id, ValidateFeedbackRequest request) {
        Feedback feedback = findFeedbackOrThrow(id);

        boolean scoresAdjusted = false;
        if (request.adjustedGrammarScore() != null) {
            feedback.setGrammarScore(request.adjustedGrammarScore());
            scoresAdjusted = true;
        }
        if (request.adjustedLexiconScore() != null) {
            feedback.setLexiconScore(request.adjustedLexiconScore());
            scoresAdjusted = true;
        }

        boolean validated = request.validated() == null || request.validated();
        if (scoresAdjusted) {
            feedback.setStatus(FeedbackStatus.ADJUSTED);
        } else if (validated) {
            feedback.setStatus(FeedbackStatus.VALIDATED);
        }

        TrainerReview review = new TrainerReview();
        review.setTrainerId(request.trainerId());
        review.setComment(request.comment());
        review.setAdjustedGrammarScore(request.adjustedGrammarScore());
        review.setAdjustedLexiconScore(request.adjustedLexiconScore());
        review.setValidated(validated);
        feedback.addTrainerReview(review);

        Feedback saved = feedbackRepository.save(feedback);
        feedbackEventPublisher.publishFeedbackValidated(saved);
        return FeedbackResponse.fromEntity(saved);
    }

    @Override
    public FeedbackResponse addTrainerComment(Long id, TrainerCommentRequest request) {
        Feedback feedback = findFeedbackOrThrow(id);
        TrainerReview review = new TrainerReview();
        review.setTrainerId(request.trainerId());
        review.setComment(request.comment());
        review.setValidated(false);
        feedback.addTrainerReview(review);

        Feedback saved = feedbackRepository.save(feedback);
        return FeedbackResponse.fromEntity(saved);
    }

    private Feedback findFeedbackOrThrow(Long id) {
        return feedbackRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Feedback introuvable avec id=" + id));
    }

    private void applyRequestFields(Feedback feedback, FeedbackRequest request) {
        feedback.setRecordingId(request.recordingId());
        feedback.setUserId(request.userId());
        feedback.setOverallSummary(request.overallSummary());
        feedback.setGrammarScore(request.grammarScore());
        feedback.setLexiconScore(request.lexiconScore());
        feedback.setIntonationScore(request.intonationScore());
        feedback.setEstimatedLevel(request.estimatedLevel());

        if (request.corrections() != null) {
            for (CorrectionRequest cr : request.corrections()) {
                feedback.addCorrection(toCorrectionEntity(cr));
            }
        }
        if (request.exercises() != null) {
            for (ExerciseRequest er : request.exercises()) {
                feedback.addExercise(toExerciseEntity(er));
            }
        }
    }

    private Correction toCorrectionEntity(CorrectionRequest cr) {
        Correction c = new Correction();
        c.setType(cr.type());
        c.setOriginalSegment(cr.originalSegment());
        c.setSuggestedReformulation(cr.suggestedReformulation());
        c.setExplanation(cr.explanation());
        c.setRecurrentError(Boolean.TRUE.equals(cr.recurrentError()));
        return c;
    }

    private Exercise toExerciseEntity(ExerciseRequest er) {
        Exercise e = new Exercise();
        e.setUserId(er.userId());
        e.setTitle(er.title());
        e.setTargetCriterion(er.targetCriterion());
        e.setTargetLevel(er.targetLevel());
        e.setInstructions(er.instructions());
        e.setCompleted(Boolean.TRUE.equals(er.completed()));
        return e;
    }
}
