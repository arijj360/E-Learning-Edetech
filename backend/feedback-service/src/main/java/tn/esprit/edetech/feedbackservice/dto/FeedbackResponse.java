package tn.esprit.edetech.feedbackservice.dto;

import tn.esprit.edetech.feedbackservice.dto.analysis.AnalysisDto;
import tn.esprit.edetech.feedbackservice.entities.Feedback;
import tn.esprit.edetech.feedbackservice.entities.FeedbackStatus;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Représentation DTO complète d'un feedback avec ses corrections, exercices,
 * avis du formateur et, lorsque disponible, les données d'analyse issues d'analysis-service.
 */
public record FeedbackResponse(
        Long id,
        Long recordingId,
        Long userId,
        String overallSummary,
        Double grammarScore,
        Double lexiconScore,
        Double intonationScore,
        String estimatedLevel,
        FeedbackStatus status,
        LocalDateTime createdAt,
        AnalysisDto analysis,
        List<CorrectionResponse> corrections,
        List<ExerciseResponse> exercises,
        List<TrainerReviewResponse> trainerReviews
) {
    public static FeedbackResponse fromEntity(Feedback f, AnalysisDto analysis) {
        return new FeedbackResponse(
                f.getId(),
                f.getRecordingId(),
                f.getUserId(),
                f.getOverallSummary(),
                f.getGrammarScore(),
                f.getLexiconScore(),
                f.getIntonationScore(),
                f.getEstimatedLevel(),
                f.getStatus(),
                f.getCreatedAt(),
                analysis,
                f.getCorrections().stream().map(CorrectionResponse::fromEntity).toList(),
                f.getExercises().stream().map(ExerciseResponse::fromEntity).toList(),
                f.getTrainerReviews().stream().map(TrainerReviewResponse::fromEntity).toList()
        );
    }

    public static FeedbackResponse fromEntity(Feedback f) {
        return fromEntity(f, null);
    }
}
