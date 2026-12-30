package tn.esprit.edetech.feedbackservice.clients;

import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;
import tn.esprit.edetech.feedbackservice.dto.UserSummaryDto;

/**
 * Fallback Resilience4j pour UserProgressClient lorsque user-progress-service est indisponible.
 */
@Component
@Slf4j
public class UserProgressClientFallbackFactory implements FallbackFactory<UserProgressClient> {

    @Override
    public UserProgressClient create(Throwable cause) {
        log.warn("Fallback activé pour user-progress-service : {}", cause.getMessage());
        return userId -> UserSummaryDto.unavailable(
                userId,
                "user-progress-service temporairement indisponible : " + cause.getMessage()
        );
    }
}
