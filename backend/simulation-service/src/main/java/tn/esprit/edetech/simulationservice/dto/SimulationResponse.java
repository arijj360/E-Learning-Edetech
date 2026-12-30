package tn.esprit.edetech.simulationservice.dto;

import tn.esprit.edetech.simulationservice.entities.CEFRLevel;
import tn.esprit.edetech.simulationservice.entities.ExamFormat;
import tn.esprit.edetech.simulationservice.entities.SimulationSession;
import tn.esprit.edetech.simulationservice.entities.SimulationStatus;

/** Session creee, accompagnee de la grille d'evaluation du niveau (non persistee ici). */
public record SimulationResponse(Long id, Long topicId, String topicTitle, String topicPrompt,
                                 CEFRLevel level, String language, ExamFormat examFormat,
                                 SimulationStatus status, GridDTO grid) {

    public static SimulationResponse from(SimulationSession s, GridDTO grid) {
        return new SimulationResponse(s.getId(), s.getTopicId(), s.getTopicTitle(), s.getTopicPrompt(),
                s.getLevel(), s.getLanguage(), s.getFormat(), s.getStatus(), grid);
    }
}
