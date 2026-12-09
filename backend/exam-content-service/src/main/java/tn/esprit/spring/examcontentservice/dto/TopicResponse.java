package tn.esprit.spring.examcontentservice.dto;

import tn.esprit.spring.examcontentservice.entity.CEFRLevel;
import tn.esprit.spring.examcontentservice.entity.ExamFormat;
import tn.esprit.spring.examcontentservice.entity.Topic;

import java.time.LocalDateTime;

public record TopicResponse(Long id, String title, String prompt, CEFRLevel level, String language,
                            ExamFormat format, Integer preparationTimeMin, LocalDateTime createdAt) {

    public static TopicResponse from(Topic t) {
        return new TopicResponse(t.getId(), t.getTitle(), t.getPrompt(), t.getLevel(), t.getLanguage(),
                t.getFormat(), t.getPreparationTimeMin(), t.getCreatedAt());
    }
}
