package tn.esprit.edetech.feedbackservice.clients;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;
import tn.esprit.edetech.feedbackservice.dto.analysis.AnalysisDto;

import java.util.Collections;
import java.util.List;

/**
 * Fallback Resilience4j pour AnalysisClient : retourne une réponse dégradée explicite
 * lorsque analysis-service est indisponible ou ne répond pas.
 */
@Component
public class AnalysisClientFallbackFactory implements FallbackFactory<AnalysisClient> {

    private static final Logger log = LoggerFactory.getLogger(AnalysisClientFallbackFactory.class);

    @Override
    public AnalysisClient create(Throwable cause) {
        log.warn("Fallback activé pour analysis-service : {}", cause.getMessage());
        return new AnalysisClient() {
            @Override
            public String hello() {
                return "analysis-service temporairement indisponible (fallback : " + cause.getMessage() + ")";
            }

            @Override
            public AnalysisDto getAnalysisByRecordingId(Long recordingId) {
                return AnalysisDto.unavailable(
                        recordingId,
                        null,
                        "analysis-service indisponible ou endpoint non disponible : " + cause.getMessage()
                );
            }

            @Override
            public List<AnalysisDto> getAnalysesByUserId(Long userId) {
                return Collections.emptyList();
            }
        };
    }
}
