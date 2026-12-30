package com.edetech.recordservice.dto;

import com.edetech.recordservice.entity.RecordingStatus;
import com.edetech.recordservice.entity.StatusHistory;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Schema(description = "Changement de statut d'un enregistrement")
public record StatusHistoryResponse(
        @Schema(description = "Statut précédent (null au dépôt)") RecordingStatus from,
        @Schema(description = "Nouveau statut") RecordingStatus to,
        @Schema(description = "Précision, par exemple la cause d'un échec") String reason,
        LocalDateTime changedAt
) {
    public static StatusHistoryResponse from(StatusHistory history) {
        return new StatusHistoryResponse(
                history.getFromStatus(), history.getToStatus(), history.getReason(), history.getChangedAt());
    }
}
