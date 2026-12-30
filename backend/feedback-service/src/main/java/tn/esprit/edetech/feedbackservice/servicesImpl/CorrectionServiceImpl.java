package tn.esprit.edetech.feedbackservice.servicesImpl;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.edetech.feedbackservice.dto.CorrectionRequest;
import tn.esprit.edetech.feedbackservice.dto.CorrectionResponse;
import tn.esprit.edetech.feedbackservice.entities.Correction;
import tn.esprit.edetech.feedbackservice.entities.Feedback;
import tn.esprit.edetech.feedbackservice.exceptions.ResourceNotFoundException;
import tn.esprit.edetech.feedbackservice.repositories.CorrectionRepository;
import tn.esprit.edetech.feedbackservice.repositories.FeedbackRepository;
import tn.esprit.edetech.feedbackservice.services.CorrectionService;

import java.util.List;

/**
 * Implémentation du service de gestion des corrections linguistiques.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class CorrectionServiceImpl implements CorrectionService {

    private final CorrectionRepository correctionRepository;
    private final FeedbackRepository feedbackRepository;

    @Override
    @Transactional(readOnly = true)
    public List<CorrectionResponse> getCorrectionsByFeedbackId(Long feedbackId) {
        return correctionRepository.findByFeedbackId(feedbackId).stream()
                .map(CorrectionResponse::fromEntity)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<CorrectionResponse> getRecurrentCorrectionsByUserId(Long userId) {
        return correctionRepository.findByFeedbackUserIdAndRecurrentErrorTrue(userId).stream()
                .map(CorrectionResponse::fromEntity)
                .toList();
    }

    @Override
    public CorrectionResponse addCorrectionToFeedback(Long feedbackId, CorrectionRequest request) {
        Feedback feedback = feedbackRepository.findById(feedbackId)
                .orElseThrow(() -> new ResourceNotFoundException("Feedback introuvable avec id=" + feedbackId));

        Correction correction = new Correction();
        correction.setType(request.type());
        correction.setOriginalSegment(request.originalSegment());
        correction.setSuggestedReformulation(request.suggestedReformulation());
        correction.setExplanation(request.explanation());
        correction.setRecurrentError(Boolean.TRUE.equals(request.recurrentError()));
        correction.setFeedback(feedback);

        return CorrectionResponse.fromEntity(correctionRepository.save(correction));
    }

    @Override
    public void deleteCorrection(Long id) {
        Correction correction = correctionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Correction introuvable avec id=" + id));
        correctionRepository.delete(correction);
    }
}
