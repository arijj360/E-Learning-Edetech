package esprit.tn.certificationservice.config;

import feign.RequestInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Configuration
public class FeignTokenConfig {

    @Bean
    public RequestInterceptor bearerTokenInterceptor() {
        return template -> {
            if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes ctx) {
                String value = ctx.getRequest().getHeader(HttpHeaders.AUTHORIZATION);
                if (value != null && value.startsWith("Bearer ")) {
                    template.header(HttpHeaders.AUTHORIZATION, value);
                }
            }
        };
    }
}
