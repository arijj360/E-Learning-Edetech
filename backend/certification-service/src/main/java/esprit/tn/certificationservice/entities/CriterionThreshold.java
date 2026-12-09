package esprit.tn.certificationservice.entities;

import com.fasterxml.jackson.annotation.JsonBackReference;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class CriterionThreshold {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String criterion;   // référence au Criterion de exam-content-service
    private Double minScore;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "certification_level_id")
    @JsonBackReference("level-thresholds")
    private CertificationLevel certificationLevel;
}
