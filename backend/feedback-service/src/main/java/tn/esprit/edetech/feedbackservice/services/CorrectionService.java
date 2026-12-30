package tn.esprit.edetech.feedbackservice.services;

import tn.esprit.edetech.feedbackservice.dto.CorrectionRequest;
import tn.esprit.edetech.feedbackservice.dto.CorrectionResponse;

import java.util.List;

/**
 * Service de gestion des corrections linguistiques associées aux feedbacks.
 */
public interface CorrectionService {

    List<CorrectionResponse> getCorrectionsByFeedbackId(Long feedbackId);

    List<CorrectionResponse> getRecurrentCorrectionsByUserId(Long userId);

    CorrectionResponse addCorrectionToFeedback(Long feedbackId, CorrectionRequest request);

    void deleteCorrection(Long id);
}
