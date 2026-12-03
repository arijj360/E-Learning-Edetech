package tn.esprit.spring.examcontentservice.service;

import tn.esprit.spring.examcontentservice.dto.DescriptorRequest;
import tn.esprit.spring.examcontentservice.dto.DescriptorResponse;

import java.util.List;

public interface DescriptorService {
    DescriptorResponse create(DescriptorRequest request);
    List<DescriptorResponse> findAll(Long gridId);
    DescriptorResponse findById(Long id);
    DescriptorResponse update(Long id, DescriptorRequest request);
    void delete(Long id);
}
