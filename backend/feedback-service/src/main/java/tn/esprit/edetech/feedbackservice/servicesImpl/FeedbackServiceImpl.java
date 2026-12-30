package tn.esprit.edetech.feedbackservice.servicesImpl;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.edetech.feedbackservice.clients.AnalysisClient;
import tn.esprit.edetech.feedbackservice.dto.CorrectionRequest;
import tn.esprit.edetech.feedbackservice.dto.ExerciseRequest;
import tn.esprit.edetech.feedbackservice.dto.FeedbackRequest;
import tn.esprit.edetech.feedbackservice.dto.FeedbackResponse;
import tn.esprit.edetech.feedbackservice.dto.TrainerCommentRequest;
import tn.esprit.edetech.feedbackservice.dto.ValidateFeedbackRequest;
import tn.esprit.edetech.feedbackservice.dto.analysis.AnalysisDto;
import tn.esprit.edetech.feedbackservice.dto.analysis.CriterionScoreDto;
import tn.esprit.edetech.feedbackservice.dto.analysis.PauseDto;
import tn.esprit.edetech.feedbackservice.dto.analysis.WordResultDto;
import tn.esprit.edetech.feedbackservice.entities.Correction;
import tn.esprit.edetech.feedbackservice.entities.CorrectionType;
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
 * Implémentation du service Feedback avec persistance JPA et appels OpenFeign vers analysis-service.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class FeedbackServiceImpl implements FeedbackService {

    private final FeedbackRepository feedbackRepository;
    private final AnalysisClient analysisClient;
    private final FeedbackEventPublisher feedbackEventPublisher;

    @Override
    public String hello() {
        return "hello service feedback";
    }

    @Override
    public String checkAnalysisServiceHealth() {
        return analysisClient.hello();
    }

    @Override
    @Transactional(readOnly = true)
    public List<AnalysisDto> getAnalysesByUserIdFromAnalysisService(Long userId) {
        return analysisClient.getAnalysesByUserId(userId);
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
        AnalysisDto analysis = analysisClient.getAnalysisByRecordingId(feedback.getRecordingId());
        return FeedbackResponse.fromEntity(feedback, analysis);
    }

    @Override
    @Transactional(readOnly = true)
    public FeedbackResponse getFeedbackByRecordingId(Long recordingId) {
        Feedback feedback = feedbackRepository.findByRecordingId(recordingId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Aucun feedback trouvé pour l'enregistrement id=" + recordingId));
        AnalysisDto analysis = analysisClient.getAnalysisByRecordingId(recordingId);
        return FeedbackResponse.fromEntity(feedback, analysis);
    }

    @Override
    @Transactional(readOnly = true)
    public List<FeedbackResponse> getFeedbacksByUserId(Long userId) {
        return feedbackRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(FeedbackResponse::fromEntity)
                .toList();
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
        feedbackEventPublisher.publishFeedbackCreated(saved);
        return FeedbackResponse.fromEntity(saved);
    }

    @Override
    public FeedbackResponse generateFeedbackFromAnalysis(Long recordingId, Long userId) {
        if (feedbackRepository.existsByRecordingId(recordingId)) {
            throw new DuplicateResourceException(
                    "Un feedback existe déjà pour l'enregistrement id=" + recordingId);
        }

        AnalysisDto analysis = analysisClient.getAnalysisByRecordingId(recordingId);
        Feedback feedback = new Feedback();
        feedback.setRecordingId(recordingId);
        feedback.setUserId(userId != null ? userId : analysis.getUserId());
        feedback.setStatus(FeedbackStatus.AUTO_GENERATED);

        if (!analysis.isAvailable()) {
            throw new ServiceUnavailableException(
                    "Service analysis-service indisponible : " + analysis.getNotice());
        }
        populateFeedbackFromAnalysis(feedback, analysis);

        Feedback saved = feedbackRepository.save(feedback);
        feedbackEventPublisher.publishFeedbackCreated(saved);
        return FeedbackResponse.fromEntity(saved, analysis);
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

    private void populateFeedbackFromAnalysis(Feedback feedback, AnalysisDto analysis) {
        double grammar = extractScore(analysis.getCriterionScores(), "grammaire", 12.0);
        double lexicon = extractScore(analysis.getCriterionScores(), "lexique", 12.0);
        double intonation = extractScore(analysis.getCriterionScores(), "intonation", 12.0);

        feedback.setGrammarScore(grammar);
        feedback.setLexiconScore(lexicon);
        feedback.setIntonationScore(intonation);

        double average = (grammar + lexicon + intonation) / 3.0;
        String level = estimateCefrLevel(average);
        feedback.setEstimatedLevel(level);
        feedback.setOverallSummary(String.format(
                "Analyse vocale traitée (niveau estimé %s) — Grammaire: %.1f, Lexique: %.1f, Intonation: %.1f.",
                level, grammar, lexicon, intonation));

        if (analysis.getMots() != null) {
            for (WordResultDto word : analysis.getMots()) {
                if (word.scorePronoc() != null && word.scorePronoc() < 70.0) {
                    Correction correction = new Correction();
                    correction.setType(CorrectionType.PRONUNCIATION);
                    correction.setOriginalSegment(word.mot());
                    correction.setSuggestedReformulation("Travailler l'articulation du mot : " + word.mot());
                    correction.setExplanation("Score de prononciation inférieur au seuil (" + word.scorePronoc() + "%).");
                    correction.setRecurrentError(true);
                    feedback.addCorrection(correction);
                }
            }
        }

        if (analysis.getPauses() != null) {
            long longPauses = analysis.getPauses().stream()
                    .filter(p -> p.dureeMs() != null && p.dureeMs() > 800)
                    .count();
            if (longPauses > 0) {
                Exercise pauseExercise = new Exercise();
                pauseExercise.setUserId(feedback.getUserId());
                pauseExercise.setTitle("Fluidité et gestion des pauses");
                pauseExercise.setTargetCriterion("INTONATION");
                pauseExercise.setTargetLevel(level);
                pauseExercise.setInstructions("Relire le passage à voix haute en limitant les pauses de plus de 800 ms ("
                        + longPauses + " détectée(s)).");
                pauseExercise.setCompleted(false);
                feedback.addExercise(pauseExercise);
            }
        }
    }

    private double extractScore(List<CriterionScoreDto> scores, String targetCriterion, double fallback) {
        if (scores == null) {
            return fallback;
        }
        return scores.stream()
                .filter(s -> s.critere() != null && s.critere().toLowerCase().contains(targetCriterion))
                .map(CriterionScoreDto::score)
                .filter(score -> score != null)
                .findFirst()
                .orElse(fallback);
    }

    private String estimateCefrLevel(double averageOutOf20) {
        if (averageOutOf20 >= 17.0) {
            return "C2";
        }
        if (averageOutOf20 >= 14.5) {
            return "C1";
        }
        if (averageOutOf20 >= 12.0) {
            return "B2";
        }
        return "B1";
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
