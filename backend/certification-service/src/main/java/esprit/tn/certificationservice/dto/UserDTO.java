package esprit.tn.certificationservice.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** Miroir de UserResponse (user-progress-service). */
@Data @NoArgsConstructor @AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class UserDTO {
    private Long id;
    private String firstName;
    private String lastName;
    private String email;
    private String role;
    private Long establishmentId;
    private String establishmentName;
    private Long groupId;
    private String groupName;
    private String targetLevel;
    private LocalDateTime createdAt;
}