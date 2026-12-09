package tn.esprit.spring.examcontentservice.service;

import tn.esprit.spring.examcontentservice.dto.CriterionRequest;
import tn.esprit.spring.examcontentservice.dto.CriterionResponse;

import java.util.List;

public interface CriterionService {
    CriterionResponse create(CriterionRequest request);
    List<CriterionResponse> findAll();
    CriterionResponse findById(Long id);
    CriterionResponse update(Long id, CriterionRequest request);
    void delete(Long id);
}
