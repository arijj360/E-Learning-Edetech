package tn.esprit.edetech.feedbackservice.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * DTO représentant un apprenant récupéré depuis user-progress-service via OpenFeign.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record UserSummaryDto(
        Long id,
        String firstName,
        String lastName,
        String email,
        String role,
        String targetLevel,
        boolean available,
        String notice
) {
    public UserSummaryDto {
        if (notice == null) {
            available = true;
        }
    }

    public static UserSummaryDto unavailable(Long userId, String notice) {
        return new UserSummaryDto(userId, null, null, null, null, null, false, notice);
    }
}
