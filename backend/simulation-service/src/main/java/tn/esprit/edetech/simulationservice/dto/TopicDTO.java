package tn.esprit.edetech.simulationservice.dto;

import tn.esprit.edetech.simulationservice.entities.CEFRLevel;
import tn.esprit.edetech.simulationservice.entities.ExamFormat;

/** Copie du contrat de exam-content-service : garder les memes noms de champs. */
public record TopicDTO(Long id, String title, String prompt, CEFRLevel level, String language,
                       ExamFormat examFormat) {
}
