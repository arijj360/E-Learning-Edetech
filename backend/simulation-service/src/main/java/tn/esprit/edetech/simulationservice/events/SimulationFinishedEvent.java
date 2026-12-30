package tn.esprit.edetech.simulationservice.events;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Evénement publié lorsqu'une simulation est terminée.
 * Contient les informations nécessaires à l'analyse IA.
 */
public record SimulationFinishedEvent(

        String eventId,

        Long simulationId,

        String userId,

        Long topicId,

        String topicTitle,

        String topicPrompt,

        String level,

        String language,

        List<Long> audioIds,

        LocalDateTime endedAt

) {
}