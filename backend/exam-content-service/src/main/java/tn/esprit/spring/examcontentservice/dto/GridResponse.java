package tn.esprit.spring.examcontentservice.dto;

import tn.esprit.spring.examcontentservice.entity.CEFRLevel;
import tn.esprit.spring.examcontentservice.entity.Grid;

import java.util.List;

public record GridResponse(Long id, String name, CEFRLevel level, String language,
                           List<CriterionResponse> criteria, List<DescriptorResponse> descriptors) {

    public static GridResponse from(Grid g) {
        return new GridResponse(g.getId(), g.getName(), g.getLevel(), g.getLanguage(),
                g.getCriteria().stream().map(CriterionResponse::from).toList(),
                g.getDescriptors().stream().map(DescriptorResponse::from).toList());
    }
}
