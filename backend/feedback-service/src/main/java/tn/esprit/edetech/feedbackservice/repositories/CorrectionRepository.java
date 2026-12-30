package tn.esprit.edetech.feedbackservice.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import tn.esprit.edetech.feedbackservice.entities.Correction;

import java.util.List;

@Repository
public interface CorrectionRepository extends JpaRepository<Correction, Long> {

    List<Correction> findByFeedbackId(Long feedbackId);

    List<Correction> findByFeedbackUserIdAndRecurrentErrorTrue(Long userId);
}
