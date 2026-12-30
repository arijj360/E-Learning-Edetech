package tn.esprit.edetech.simulationservice.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record UserDto(
        @JsonAlias("id") String userId,
        String role,
        String language,
        String targetLevel
) {
        public UserDto(String userId, String role, String language) {
                this(userId, role, language, null);
        }
}