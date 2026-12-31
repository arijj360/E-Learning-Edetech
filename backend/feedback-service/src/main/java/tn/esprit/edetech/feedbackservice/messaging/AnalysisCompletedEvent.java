package tn.esprit.edetech.feedbackservice.messaging;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.text.Normalizer;
import java.util.*;
import tn.esprit.edetech.feedbackservice.dto.FeedbackRequest;

@JsonIgnoreProperties(ignoreUnknown = true)
public record AnalysisCompletedEvent(String analysisId, Long recordingId, String userId,
                                     List<Criterion> criterionScores) {
    public record Criterion(String critere, Double score) {}

    private static String key(String label) {
        String name = Normalizer.normalize(label.trim().toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return switch (name) {
            case "grammaire" -> "grammar";
            case "lexicon", "lexique", "vocabulaire" -> "vocabulary";
            case "prononciation" -> "pronunciation";
            case "fluidite" -> "fluency";
            default -> name;
        };
    }

    public FeedbackRequest request() {
        if (analysisId == null || analysisId.isBlank() || recordingId == null || recordingId < 1
                || userId == null || !userId.matches("[0-9]+") || Long.parseLong(userId) < 1
                || criterionScores == null || criterionScores.isEmpty() || criterionScores.size() > 20) {
            throw new IllegalArgumentException("Invalid analysis identifiers or scores");
        }
        Map<String,Double> scores = new LinkedHashMap<>();
        for (Criterion c : criterionScores) {
            if (c == null || c.critere() == null || c.critere().isBlank() || c.critere().length() > 50
                    || c.score() == null || !Double.isFinite(c.score()) || c.score() < 0 || c.score() > 100
                    || scores.putIfAbsent(key(c.critere()), c.score()) != null) {
                throw new IllegalArgumentException("Invalid or duplicate criterion");
            }
        }
        if (!scores.containsKey("grammar") || !scores.containsKey("vocabulary")) {
            throw new IllegalArgumentException("Missing grammar or vocabulary");
        }
        StringJoiner summary = new StringJoiner(" | ");
        scores.forEach((label, value) -> summary.add(label + " " + value + "/100"));
        // The exam target is not an estimated learner level.
        return new FeedbackRequest(recordingId, Long.valueOf(userId), summary.toString(),
                scores.get("grammar"), scores.get("vocabulary"), scores.get("intonation"),
                null, List.of(), List.of());
    }
}
