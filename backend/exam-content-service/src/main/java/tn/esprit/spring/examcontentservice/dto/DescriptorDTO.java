package tn.esprit.spring.examcontentservice.dto;

import tn.esprit.spring.examcontentservice.entity.Descriptor;

/** Contrat expose aux autres microservices (copie dans simulation-service). criterionId peut etre null. */
public record DescriptorDTO(Long id, String text, Long criterionId) {

    public static DescriptorDTO from(Descriptor d) {
        return new DescriptorDTO(d.getId(), d.getText(),
                d.getCriterion() == null ? null : d.getCriterion().getId());
    }
}
