package tn.esprit.edetech.feedbackservice.servicesImpl;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.edetech.feedbackservice.dto.FeedbackRequestDto;
import tn.esprit.edetech.feedbackservice.dto.FeedbackResponseDto;
import tn.esprit.edetech.feedbackservice.dto.FeedbackWithProgressDto;
import tn.esprit.edetech.feedbackservice.dto.ProgressUpdateDto;
import tn.esprit.edetech.feedbackservice.dto.UserDto;
import tn.esprit.edetech.feedbackservice.dto.UserProgressDto;
import tn.esprit.edetech.feedbackservice.entities.Feedback;
import tn.esprit.edetech.feedbackservice.entities.FeedbackStatus;
import tn.esprit.edetech.feedbackservice.messaging.FeedbackCreatedEvent;
import tn.esprit.edetech.feedbackservice.messaging.FeedbackEventPublisher;
import tn.esprit.edetech.feedbackservice.repositories.FeedbackRepository;
import tn.esprit.edetech.feedbackservice.services.FeedbackService;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
public class FeedbackServiceImpl implements FeedbackService {

    private static final String USER_PROGRESS_BASE_URL = "http://user-progress-service";
    private static final Set<String> VALID_CEFR_LEVELS = Set.of("A1", "A2", "B1", "B2", "C1", "C2");

    private final FeedbackRepository feedbackRepository;
    private final RestTemplate restTemplate;
    private final FeedbackEventPublisher feedbackEventPublisher;

    @Override
    public String hello() {
        return "hello service feedback";
    }

    @Override
    @Transactional
    public FeedbackWithProgressDto createFeedback(FeedbackRequestDto request) {
        UserDto user = fetchUser(request.getUserId());

        Feedback feedback = new Feedback();
        feedback.setRecordingId(request.getRecordingId());
        feedback.setUserId(request.getUserId());
        feedback.setOverallSummary(request.getOverallSummary());
        feedback.setGrammarScore(request.getGrammarScore());
        feedback.setLexiconScore(request.getLexiconScore());
        feedback.setIntonationScore(request.getIntonationScore());
        feedback.setEstimatedLevel(normalizeLevel(request.getEstimatedLevel()));
        feedback.setStatus(FeedbackStatus.AUTO_GENERATED);
        feedback.setCreatedAt(LocalDateTime.now());

        Feedback saved = feedbackRepository.save(feedback);
        UserProgressDto updatedProgress = syncUserProgress(request, user);

        // Asynchronous relation: notify user-progress-service (user alert) without blocking the response
        feedbackEventPublisher.publishFeedbackCreated(new FeedbackCreatedEvent(
                saved.getId(),
                saved.getUserId(),
                saved.getEstimatedLevel(),
                calculateAverageScore(saved.getGrammarScore(), saved.getLexiconScore(),
                        saved.getIntonationScore())));

        return new FeedbackWithProgressDto(toResponseDto(saved, user), updatedProgress);
    }

    @Override
    public List<FeedbackResponseDto> getAllFeedbacks() {
        return feedbackRepository.findAll().stream()
                .map(feedback -> toResponseDto(feedback, fetchUserQuietly(feedback.getUserId())))
                .toList();
    }

    @Override
    public List<FeedbackResponseDto> getFeedbacksByUserId(Long userId) {
        return feedbackRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(feedback -> toResponseDto(feedback, null))
                .toList();
    }

    @Override
    @Transactional
    public int deleteFeedbacksByUserId(Long userId) {
        return feedbackRepository.deleteByUserId(userId);
    }

    @Override
    public FeedbackWithProgressDto getLatestFeedbackWithProgress(Long userId) {
        UserDto user = fetchUser(userId);
        UserProgressDto progress = fetchProgressQuietly(userId);
        FeedbackResponseDto latestFeedback = feedbackRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .findFirst()
                .map(feedback -> toResponseDto(feedback, user))
                .orElse(null);
        return new FeedbackWithProgressDto(latestFeedback, progress);
    }

    private UserDto fetchUser(Long userId) {
        try {
            return restTemplate.getForObject(USER_PROGRESS_BASE_URL + "/api/users/{id}", UserDto.class, userId);
        } catch (HttpClientErrorException.NotFound ex) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "User not found in user-progress-service with id: " + userId);
        } catch (RestClientException ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Unable to reach user-progress-service",
                    ex);
        }
    }

    private UserDto fetchUserQuietly(Long userId) {
        if (userId == null) {
            return null;
        }
        try {
            return restTemplate.getForObject(USER_PROGRESS_BASE_URL + "/api/users/{id}", UserDto.class, userId);
        } catch (RestClientException ex) {
            return null;
        }
    }

    private UserProgressDto fetchProgressQuietly(Long userId) {
        try {
            return restTemplate.getForObject(USER_PROGRESS_BASE_URL + "/api/progress/user/{userId}",
                    UserProgressDto.class, userId);
        } catch (RestClientException ex) {
            return null;
        }
    }

    private UserProgressDto syncUserProgress(FeedbackRequestDto request, UserDto user) {
        UserProgressDto existing = fetchProgressQuietly(request.getUserId());

        String level = normalizeCefrLevel(request.getEstimatedLevel());
        if (level == null && existing != null) {
            level = existing.getCurrentLevel();
        }
        if (level == null && user != null) {
            level = user.getTargetLevel();
        }

        Double computedScore = calculateAverageScore(request.getGrammarScore(), request.getLexiconScore(),
                request.getIntonationScore());
        if (computedScore == null && existing != null) {
            computedScore = existing.getScore();
        }

        int completedExercises = (existing != null && existing.getCompletedExercises() != null)
                ? existing.getCompletedExercises() + 1
                : 1;

        ProgressUpdateDto updateDto = new ProgressUpdateDto(
                request.getUserId(),
                level,
                computedScore,
                completedExercises);

        try {
            return restTemplate.postForObject(USER_PROGRESS_BASE_URL + "/api/progress", updateDto,
                    UserProgressDto.class);
        } catch (RestClientException ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Feedback saved, but failed to update user-progress-service", ex);
        }
    }

    private Double calculateAverageScore(Double grammar, Double lexicon, Double intonation) {
        List<Double> scores = Stream.of(grammar, lexicon, intonation)
                .filter(Objects::nonNull)
                .toList();
        if (scores.isEmpty()) {
            return null;
        }
        double avg = scores.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
        return Math.round(avg * 100.0) / 100.0;
    }

    private String normalizeLevel(String level) {
        return level == null ? null : level.trim().toUpperCase(Locale.ROOT);
    }

    private String normalizeCefrLevel(String level) {
        String normalized = normalizeLevel(level);
        return (normalized != null && VALID_CEFR_LEVELS.contains(normalized)) ? normalized : null;
    }

    private FeedbackResponseDto toResponseDto(Feedback feedback, UserDto user) {
        String fullName = user != null ? (user.getFirstName() + " " + user.getLastName()).trim() : null;
        String targetLevel = user != null ? user.getTargetLevel() : null;
        return new FeedbackResponseDto(
                feedback.getId(),
                feedback.getRecordingId(),
                feedback.getUserId(),
                fullName,
                targetLevel,
                feedback.getOverallSummary(),
                feedback.getGrammarScore(),
                feedback.getLexiconScore(),
                feedback.getIntonationScore(),
                feedback.getEstimatedLevel(),
                feedback.getStatus(),
                feedback.getCreatedAt());
    }
}
