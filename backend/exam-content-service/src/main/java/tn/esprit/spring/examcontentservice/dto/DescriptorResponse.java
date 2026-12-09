package tn.esprit.spring.examcontentservice.dto;

import tn.esprit.spring.examcontentservice.entity.Descriptor;

public record DescriptorResponse(Long id, String text, Long gridId, Long criterionId, String criterionName) {

    public static DescriptorResponse from(Descriptor d) {
        return new DescriptorResponse(d.getId(), d.getText(), d.getGrid().getId(),
                d.getCriterion() == null ? null : d.getCriterion().getId(),
                d.getCriterion() == null ? null : d.getCriterion().getName());
    }
}
