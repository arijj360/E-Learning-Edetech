package esprit.tn.certificationservice.entities;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class Attestation {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true)
    private String reference;
    private String userKeycloakId;
    private Long simulationId;   // vers simulation-service

    @Enumerated(EnumType.STRING)
    private CEFRLevel cecrLevel;
    private Double globalScore;
    private LocalDateTime issuedAt;

    @ManyToOne
    @JoinColumn(name = "certification_id")
    @JsonIgnoreProperties("levels")
    private Certification certification;

    @OneToMany(mappedBy = "attestation", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonManagedReference("att-details")
    private List<AttestationCriterionScore> details = new ArrayList<>();
}
