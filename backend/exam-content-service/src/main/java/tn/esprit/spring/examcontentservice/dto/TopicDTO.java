package tn.esprit.spring.examcontentservice.dto;

import tn.esprit.spring.examcontentservice.entity.CEFRLevel;
import tn.esprit.spring.examcontentservice.entity.ExamFormat;
import tn.esprit.spring.examcontentservice.entity.Topic;

/** Contrat expose aux autres microservices (copie dans simulation-service). */
public record TopicDTO(Long id, String title, String prompt, CEFRLevel level, String language,
                       ExamFormat examFormat) {

    public static TopicDTO from(Topic t) {
        return new TopicDTO(t.getId(), t.getTitle(), t.getPrompt(), t.getLevel(), t.getLanguage(), t.getFormat());
    }
}
