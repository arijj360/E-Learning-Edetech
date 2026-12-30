package tn.esprit.edetech.simulationservice.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Miroir de Certification (certification-service), sans la liste des niveaux. */
@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class CertificationDTO {
    private Long id;
    private String code;
    private String name;
    private String organization;
    private String language;
}