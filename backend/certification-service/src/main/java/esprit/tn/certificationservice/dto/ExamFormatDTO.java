package esprit.tn.certificationservice.dto;

import esprit.tn.certificationservice.entities.CEFRLevel;
import lombok.*;
import java.util.List;

/** Format d'épreuve exposé à simulation-service (Feign : format et durée de l'épreuve). */
@Data @NoArgsConstructor @AllArgsConstructor
public class ExamFormatDTO {
    private String certificationCode;
    private CEFRLevel cecrLevel;
    private Double passingScore;
    private int totalDurationMin;
    private int preparationTimeMin;
    private int nbParts;
    private List<ExamPartDTO> parts;
}
