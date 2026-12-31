package tn.esprit.spring.examcontentservice.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.spring.examcontentservice.dto.GridDTO;
import tn.esprit.spring.examcontentservice.dto.GridRequest;
import tn.esprit.spring.examcontentservice.dto.GridResponse;
import tn.esprit.spring.examcontentservice.entity.CEFRLevel;
import tn.esprit.spring.examcontentservice.entity.Criterion;
import tn.esprit.spring.examcontentservice.entity.Grid;
import tn.esprit.spring.examcontentservice.exception.ResourceNotFoundException;
import tn.esprit.spring.examcontentservice.metrics.ExamContentMetrics;
import tn.esprit.spring.examcontentservice.repository.CriterionRepository;
import tn.esprit.spring.examcontentservice.repository.GridRepository;
import tn.esprit.spring.examcontentservice.service.GridService;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional
public class GridServiceImpl implements GridService {

    private final GridRepository gridRepository;
    private final CriterionRepository criterionRepository;
    private final ExamContentMetrics metrics;

    @Override
    public GridResponse create(GridRequest request) {
        Grid grid = new Grid();
        apply(grid, request);
        return GridResponse.from(gridRepository.save(grid));
    }

    @Override
    @Transactional(readOnly = true)
    public List<GridResponse> findAll(CEFRLevel level, String language) {
        String lang = language == null || language.isBlank() ? null : language.trim();
        return gridRepository.search(level, lang).stream().map(GridResponse::from).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public GridResponse findById(Long id) {
        return GridResponse.from(get(id));
    }

    /** S'il existe plusieurs grilles pour ce niveau et cette langue, la plus ancienne est renvoyee. */
    @Override
    @Transactional(readOnly = true)
    public GridDTO findByLevelAndLanguage(CEFRLevel level, String language) {
        metrics.gridRequested(level);
        return gridRepository.search(level, language.trim()).stream()
                .findFirst()
                .map(GridDTO::from)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Aucune grille pour le niveau " + level + " et la langue " + language));
    }

    @Override
    public GridResponse update(Long id, GridRequest request) {
        Grid grid = get(id);
        apply(grid, request);
        return GridResponse.from(grid);
    }

    /** Supprime la grille et ses descripteurs ; les criteres sont conserves. */
    @Override
    public void delete(Long id) {
        gridRepository.delete(get(id));
    }

    @Override
    public GridResponse addCriterion(Long gridId, Long criterionId) {
        Grid grid = get(gridId);
        grid.getCriteria().add(getCriterion(criterionId));
        return GridResponse.from(grid);
    }

    @Override
    public GridResponse removeCriterion(Long gridId, Long criterionId) {
        Grid grid = get(gridId);
        grid.getCriteria().remove(getCriterion(criterionId));
        return GridResponse.from(grid);
    }

    private void apply(Grid grid, GridRequest r) {
        grid.setName(r.name().trim());
        grid.setLevel(r.level());
        grid.setLanguage(r.language().trim());
        if (r.criterionIds() != null) {
            Set<Criterion> criteria = new LinkedHashSet<>();
            r.criterionIds().forEach(cid -> criteria.add(getCriterion(cid)));
            grid.getCriteria().clear();
            grid.getCriteria().addAll(criteria);
        }
    }

    private Grid get(Long id) {
        return gridRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Grille", id));
    }

    private Criterion getCriterion(Long id) {
        return criterionRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Critere", id));
    }
}
