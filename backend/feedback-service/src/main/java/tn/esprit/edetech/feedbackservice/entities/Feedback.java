package tn.esprit.edetech.feedbackservice.entities;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "feedback")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Feedback {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true)
    private Long recordingId;

    private Long userId;

    @Column(length = 2000)
    private String overallSummary;

    private Double grammarScore;

    private Double lexiconScore;

    private Double intonationScore;

    private String estimatedLevel;

    @Enumerated(EnumType.STRING)
    private FeedbackStatus status;

    private LocalDateTime createdAt;

    @OneToMany(mappedBy = "feedback", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Correction> corrections = new ArrayList<>();

    @OneToMany(mappedBy = "feedback", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Exercise> exercises = new ArrayList<>();

    @OneToMany(mappedBy = "feedback", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<TrainerReview> trainerReviews = new ArrayList<>();

    @PrePersist
    public void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = LocalDateTime.now();
        }
        if (this.status == null) {
            this.status = FeedbackStatus.AUTO_GENERATED;
        }
    }

    public void addCorrection(Correction correction) {
        correction.setFeedback(this);
        this.corrections.add(correction);
    }

    public void addExercise(Exercise exercise) {
        exercise.setFeedback(this);
        if (exercise.getUserId() == null) {
            exercise.setUserId(this.userId);
        }
        this.exercises.add(exercise);
    }

    public void addTrainerReview(TrainerReview review) {
        review.setFeedback(this);
        this.trainerReviews.add(review);
    }
}
