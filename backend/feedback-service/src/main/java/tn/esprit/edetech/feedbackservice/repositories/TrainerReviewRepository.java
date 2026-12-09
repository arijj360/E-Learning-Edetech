package tn.esprit.edetech.feedbackservice.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import tn.esprit.edetech.feedbackservice.entities.TrainerReview;

import java.util.List;

@Repository
public interface TrainerReviewRepository extends JpaRepository<TrainerReview, Long> {

    List<TrainerReview> findByFeedbackIdOrderByReviewedAtDesc(Long feedbackId);

    List<TrainerReview> findByTrainerId(Long trainerId);
}
