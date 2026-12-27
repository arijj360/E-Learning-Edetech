package tn.esprit.edetech.feedbackservice.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import tn.esprit.edetech.feedbackservice.entities.Feedback;

import java.util.List;

@Repository
public interface FeedbackRepository extends JpaRepository<Feedback, Long> {

    @Modifying
    @Query("delete from Feedback f where f.userId = :userId")
    int deleteByUserId(@Param("userId") Long userId);

    List<Feedback> findByUserIdOrderByCreatedAtDesc(Long userId);
}
