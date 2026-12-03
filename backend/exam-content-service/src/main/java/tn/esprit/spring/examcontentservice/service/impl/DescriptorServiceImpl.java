package tn.esprit.spring.examcontentservice.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.spring.examcontentservice.dto.DescriptorRequest;
import tn.esprit.spring.examcontentservice.dto.DescriptorResponse;
import tn.esprit.spring.examcontentservice.entity.Descriptor;
import tn.esprit.spring.examcontentservice.entity.Grid;
import tn.esprit.spring.examcontentservice.exception.ResourceNotFoundException;
import tn.esprit.spring.examcontentservice.repository.CriterionRepository;
import tn.esprit.spring.examcontentservice.repository.DescriptorRepository;
import tn.esprit.spring.examcontentservice.repository.GridRepository;
import tn.esprit.spring.examcontentservice.service.DescriptorService;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class DescriptorServiceImpl implements DescriptorService {

    private final DescriptorRepository descriptorRepository;
    private final GridRepository gridRepository;
    private final CriterionRepository criterionRepository;

    @Override
    public DescriptorResponse create(DescriptorRequest request) {
        Descriptor descriptor = new Descriptor();
        apply(descriptor, request);
        descriptor.getGrid().getDescriptors().add(descriptor);
        return DescriptorResponse.from(descriptorRepository.save(descriptor));
    }

    @Override
    @Transactional(readOnly = true)
    public List<DescriptorResponse> findAll(Long gridId) {
        List<Descriptor> list = gridId == null
                ? descriptorRepository.findAll()
                : descriptorRepository.findByGridIdOrderByIdAsc(gridId);
        return list.stream().map(DescriptorResponse::from).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public DescriptorResponse findById(Long id) {
        return DescriptorResponse.from(get(id));
    }

    @Override
    public DescriptorResponse update(Long id, DescriptorRequest request) {
        Descriptor descriptor = get(id);
        Grid oldGrid = descriptor.getGrid();
        apply(descriptor, request);
        if (oldGrid != descriptor.getGrid()) {
            oldGrid.getDescriptors().remove(descriptor);
            descriptor.getGrid().getDescriptors().add(descriptor);
        }
        return DescriptorResponse.from(descriptor);
    }

    @Override
    public void delete(Long id) {
        Descriptor descriptor = get(id);
        descriptor.getGrid().getDescriptors().remove(descriptor); // orphanRemoval supprime la ligne
    }

    private void apply(Descriptor d, DescriptorRequest r) {
        d.setText(r.text().trim());
        d.setGrid(gridRepository.findById(r.gridId())
                .orElseThrow(() -> new ResourceNotFoundException("Grille", r.gridId())));
        d.setCriterion(r.criterionId() == null ? null : criterionRepository.findById(r.criterionId())
                .orElseThrow(() -> new ResourceNotFoundException("Critere", r.criterionId())));
    }

    private Descriptor get(Long id) {
        return descriptorRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Descripteur", id));
    }
}
