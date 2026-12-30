package tn.esprit.edetech.feedbackservice.clients;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import tn.esprit.edetech.feedbackservice.dto.UserSummaryDto;

/**
 * Client déclaratif OpenFeign pour communiquer de façon synchrone avec user-progress-service
 * par son nom logique Eureka, avec Circuit Breaker et Fallback Resilience4j.
 */
@FeignClient(
        name = "user-progress-service",
        path = "/api/users",
        configuration = FeignConfig.class,
        fallbackFactory = UserProgressClientFallbackFactory.class
)
public interface UserProgressClient {

    @GetMapping("/{id}")
    UserSummaryDto getUserById(@PathVariable("id") Long id);
}
