package tn.esprit.spring.examcontentservice.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.spring.examcontentservice.dto.CriterionRequest;
import tn.esprit.spring.examcontentservice.dto.CriterionResponse;
import tn.esprit.spring.examcontentservice.entity.Criterion;
import tn.esprit.spring.examcontentservice.exception.DuplicateResourceException;
import tn.esprit.spring.examcontentservice.exception.ResourceNotFoundException;
import tn.esprit.spring.examcontentservice.repository.CriterionRepository;
import tn.esprit.spring.examcontentservice.repository.DescriptorRepository;
import tn.esprit.spring.examcontentservice.repository.GridRepository;
import tn.esprit.spring.examcontentservice.service.CriterionService;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class CriterionServiceImpl implements CriterionService {

    private final CriterionRepository criterionRepository;
    private final GridRepository gridRepository;
    private final DescriptorRepository descriptorRepository;

    @Override
    public CriterionResponse create(CriterionRequest request) {
        if (criterionRepository.existsByNameIgnoreCase(request.name().trim())) {
            throw new DuplicateResourceException("Un critere nomme '" + request.name().trim() + "' existe deja");
        }
        Criterion criterion = new Criterion();
        apply(criterion, request);
        return CriterionResponse.from(criterionRepository.save(criterion));
    }

    @Override
    @Transactional(readOnly = true)
    public List<CriterionResponse> findAll() {
        return criterionRepository.findAll().stream().map(CriterionResponse::from).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public CriterionResponse findById(Long id) {
        return CriterionResponse.from(get(id));
    }

    @Override
    public CriterionResponse update(Long id, CriterionRequest request) {
        Criterion criterion = get(id);
        if (criterionRepository.existsByNameIgnoreCaseAndIdNot(request.name().trim(), id)) {
            throw new DuplicateResourceException("Un critere nomme '" + request.name().trim() + "' existe deja");
        }
        apply(criterion, request);
        return CriterionResponse.from(criterion);
    }

    /** Detache le critere des grilles et des descripteurs avant de le supprimer. */
    @Override
    public void delete(Long id) {
        Criterion criterion = get(id);
        gridRepository.findByCriterionId(id).forEach(g -> g.getCriteria().remove(criterion));
        descriptorRepository.findByCriterionId(id).forEach(d -> d.setCriterion(null));
        criterionRepository.delete(criterion);
    }

    private Criterion get(Long id) {
        return criterionRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Critere", id));
    }

    private static void apply(Criterion c, CriterionRequest r) {
        c.setName(r.name().trim());
        c.setDescription(r.description());
    }
}
