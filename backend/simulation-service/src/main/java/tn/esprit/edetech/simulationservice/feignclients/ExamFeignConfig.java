package tn.esprit.edetech.simulationservice.feignclients;

import feign.RequestInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpHeaders;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

// Registered only by ExamContentClient.
public class ExamFeignConfig {
    @Bean
    public RequestInterceptor examBearerToken() {
        return template -> {
            if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes ctx) {
                String value = ctx.getRequest().getHeader(HttpHeaders.AUTHORIZATION);
                if (value != null && value.regionMatches(true, 0, "Bearer ", 0, 7)) {
                    template.header(HttpHeaders.AUTHORIZATION, value);
                }
            }
        };
    }
}
