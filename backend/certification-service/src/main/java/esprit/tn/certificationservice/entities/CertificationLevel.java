package esprit.tn.certificationservice.entities;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import jakarta.persistence.*;
import lombok.*;
import java.util.ArrayList;
import java.util.List;

@Entity
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class CertificationLevel {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    private CEFRLevel cecrLevel;
    private Double passingScore;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "certification_id")
    @JsonBackReference("cert-levels")
    private Certification certification;

    @OneToOne(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "format_spec_id")
    private ExamFormatSpec format;

    @OneToMany(mappedBy = "certificationLevel", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonManagedReference("level-thresholds")
    private List<CriterionThreshold> thresholds = new ArrayList<>();
}
