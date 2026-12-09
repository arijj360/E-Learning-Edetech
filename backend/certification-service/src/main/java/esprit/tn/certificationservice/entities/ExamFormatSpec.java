package esprit.tn.certificationservice.entities;

import com.fasterxml.jackson.annotation.JsonManagedReference;
import jakarta.persistence.*;
import lombok.*;
import java.util.ArrayList;
import java.util.List;

@Entity
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class ExamFormatSpec {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private int totalDurationMin;
    private int preparationTimeMin;
    private int nbParts;

    @OneToMany(mappedBy = "formatSpec", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonManagedReference("spec-parts")
    private List<ExamPart> parts = new ArrayList<>();
}
