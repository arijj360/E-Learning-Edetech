package tn.esprit.edetech.feedbackservice.dto.analysis;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

/**
 * DTO miroir du document Analysis exposé par analysis-service (MongoDB).
 * Jamais d'entité partagée : ce DTO ne reprend que le contrat JSON distant.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class AnalysisDto {

    private String id;
    private Long recordingId;
    private Long userId;
    private LocalDateTime date;
    private List<CriterionScoreDto> criterionScores;
    private List<WordResultDto> mots;
    private List<PauseDto> pauses;
    private IntonationCurveDto intonation;

    @Builder.Default
    private boolean available = true;

    private String notice;

    /**
     * Crée une réponse dégradée explicite lorsque analysis-service est indisponible.
     */
    public static AnalysisDto unavailable(Long recordingId, Long userId, String reason) {
        return AnalysisDto.builder()
                .recordingId(recordingId)
                .userId(userId)
                .criterionScores(Collections.emptyList())
                .mots(Collections.emptyList())
                .pauses(Collections.emptyList())
                .available(false)
                .notice(reason)
                .build();
    }
}
