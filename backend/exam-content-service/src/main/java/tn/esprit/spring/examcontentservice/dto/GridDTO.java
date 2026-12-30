package tn.esprit.spring.examcontentservice.dto;

import tn.esprit.spring.examcontentservice.entity.CEFRLevel;
import tn.esprit.spring.examcontentservice.entity.Grid;

import java.util.List;

/** Contrat expose aux autres microservices (copie dans simulation-service). */
public record GridDTO(Long id, CEFRLevel niveau, String langue,
                      List<CriterionDTO> criteria, List<DescriptorDTO> descriptors) {

    /** A appeler dans une transaction : criteria et descriptors sont charges en lazy. */
    public static GridDTO from(Grid g) {
        return new GridDTO(g.getId(), g.getLevel(), g.getLanguage(),
                g.getCriteria().stream().map(CriterionDTO::from).toList(),
                g.getDescriptors().stream().map(DescriptorDTO::from).toList());
    }
}
