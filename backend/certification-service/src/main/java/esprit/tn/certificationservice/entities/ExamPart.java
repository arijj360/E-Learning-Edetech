package esprit.tn.certificationservice.entities;

import com.fasterxml.jackson.annotation.JsonBackReference;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class ExamPart {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private int partOrder;
    private String taskType;
    private int durationMin;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "format_spec_id")
    @JsonBackReference("spec-parts")
    private ExamFormatSpec formatSpec;
}
