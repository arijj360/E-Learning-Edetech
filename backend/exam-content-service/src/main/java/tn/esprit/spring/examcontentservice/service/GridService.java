package tn.esprit.spring.examcontentservice.service;

import tn.esprit.spring.examcontentservice.dto.GridDTO;
import tn.esprit.spring.examcontentservice.dto.GridRequest;
import tn.esprit.spring.examcontentservice.dto.GridResponse;
import tn.esprit.spring.examcontentservice.entity.CEFRLevel;

import java.util.List;

public interface GridService {
    GridResponse create(GridRequest request);
    List<GridResponse> findAll(CEFRLevel level, String language);
    GridResponse findById(Long id);
    GridDTO findByLevelAndLanguage(CEFRLevel level, String language);
    GridResponse update(Long id, GridRequest request);
    void delete(Long id);
    GridResponse addCriterion(Long gridId, Long criterionId);
    GridResponse removeCriterion(Long gridId, Long criterionId);
}
