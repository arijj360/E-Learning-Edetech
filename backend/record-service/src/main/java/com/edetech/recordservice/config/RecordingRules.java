package com.edetech.recordservice.config;

import com.edetech.recordservice.entity.RecordingMode;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.Map;

/** Règles métier par mode, lues dans {@code recording.rules} (application.yml). */
@ConfigurationProperties("recording")
public record RecordingRules(Map<RecordingMode, Rule> rules) {

    public RecordingRules {
        for (RecordingMode mode : RecordingMode.values()) {
            if (rules == null || !rules.containsKey(mode)) {
                throw new IllegalStateException("Regles manquantes : recording.rules." + mode);
            }
        }
    }

    public Rule of(RecordingMode mode) {
        return rules.get(mode);
    }

    @Schema(description = "Règles appliquées à un mode")
    public record Rule(
            @Schema(description = "Durée minimale en secondes") int minSeconds,
            @Schema(description = "Durée maximale en secondes") int maxSeconds,
            @Schema(description = "Tentatives par utilisateur et par session (0 = illimité)") int maxAttempts,
            @Schema(description = "Enregistrement verrouillé dès le dépôt") boolean locked
    ) {}
}
