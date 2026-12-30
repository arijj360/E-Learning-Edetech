package esprit.tn.certificationservice.entities;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class AttestationCriterionScore {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String criterion;
    private Double score;


    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "attestation_id")
    @JsonBackReference("att-details")
    private Attestation attestation;
}
