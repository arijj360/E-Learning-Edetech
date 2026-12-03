package tn.esprit.spring.examcontentservice.dto;

import tn.esprit.spring.examcontentservice.entity.Criterion;

public record CriterionResponse(Long id, String name, String description) {

    public static CriterionResponse from(Criterion c) {
        return new CriterionResponse(c.getId(), c.getName(), c.getDescription());
    }
}
