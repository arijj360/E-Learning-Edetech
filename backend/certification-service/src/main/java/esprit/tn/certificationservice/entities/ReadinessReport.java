package esprit.tn.certificationservice.entities;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class ReadinessReport {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String userKeycloakId;
    private Double globalGap;
    private Double readinessPercent;
    private String status;

    @ManyToOne
    @JoinColumn(name = "certification_id")
    @JsonIgnoreProperties("levels")
    private Certification certification;
}
