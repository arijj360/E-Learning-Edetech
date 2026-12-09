package tn.esprit.edetech.feedbackservice.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import tn.esprit.edetech.feedbackservice.entities.Exercise;

import java.util.List;

@Repository
public interface ExerciseRepository extends JpaRepository<Exercise, Long> {

    List<Exercise> findByFeedbackId(Long feedbackId);

    List<Exercise> findByUserId(Long userId);

    List<Exercise> findByUserIdAndCompletedFalse(Long userId);
}
