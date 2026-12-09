package esprit.tn.certificationservice.dto;

import lombok.*;

/** Miroir de SimulationScore (simulation-service). */
@Data @NoArgsConstructor @AllArgsConstructor
public class SimulationScoreDTO {
    private Long criterionId;
    private String criterion;   // nom du critère, optionnel (si simulation-service le fournit)
    private Double score;
    private String comment;
}
