package tn.esprit.edetech.feedbackservice.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import tn.esprit.edetech.feedbackservice.entities.Feedback;

import java.util.List;
import java.util.Optional;

@Repository
public interface FeedbackRepository extends JpaRepository<Feedback, Long> {

    Optional<Feedback> findByRecordingId(Long recordingId);

    List<Feedback> findByUserIdOrderByCreatedAtDesc(Long userId);

    boolean existsByRecordingId(Long recordingId);

    void deleteByUserId(Long userId);
}
