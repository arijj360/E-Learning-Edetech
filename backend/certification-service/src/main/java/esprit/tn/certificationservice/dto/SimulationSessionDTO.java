package esprit.tn.certificationservice.dto;

import esprit.tn.certificationservice.entities.CEFRLevel;
import jakarta.transaction.Transactional;
import lombok.*;
import java.util.ArrayList;
import java.util.List;

/** Miroir de SimulationSession (simulation-service). Les champs inconnus sont ignorés. */
@Data @NoArgsConstructor @AllArgsConstructor

public class SimulationSessionDTO {
    private Long id;
    private String userKeycloakId;
    private CEFRLevel level;
    private String language;
    private String status;            // CREATED, PREPARING, IN_PROGRESS, PAUSED, FINISHED, ABANDONED
    private CEFRLevel estimatedLevel;
    private Double overallScore;
    private List<SimulationScoreDTO> scores = new ArrayList<>();
}
