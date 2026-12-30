package tn.esprit.edetech.simulationservice.dto;

import tn.esprit.edetech.simulationservice.entities.CEFRLevel;

import java.util.List;

/** Copie du contrat de exam-content-service : garder les memes noms de champs. */
public record GridDTO(Long id, CEFRLevel niveau, String langue,
                      List<CriterionDTO> criteria, List<DescriptorDTO> descriptors) {
}
