package tn.esprit.spring.examcontentservice.dto;

import tn.esprit.spring.examcontentservice.entity.Criterion;

/** Contrat expose aux autres microservices (copie dans simulation-service). */
public record CriterionDTO(Long id, String name, String description) {

    public static CriterionDTO from(Criterion c) {
        return new CriterionDTO(c.getId(), c.getName(), c.getDescription());
    }
}
