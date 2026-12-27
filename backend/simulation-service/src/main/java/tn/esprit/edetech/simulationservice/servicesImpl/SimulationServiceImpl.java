package tn.esprit.edetech.simulationservice.servicesImpl;

import feign.FeignException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.edetech.simulationservice.dto.*;
import tn.esprit.edetech.simulationservice.entities.*;
import tn.esprit.edetech.simulationservice.feignclients.ExamContentClient;
import tn.esprit.edetech.simulationservice.feignclients.RecordingClient;
import tn.esprit.edetech.simulationservice.feignclients.UserProgressClient;
import tn.esprit.edetech.simulationservice.producer.SimulationProducer;
import tn.esprit.edetech.simulationservice.repositories.SimulationSessionRepository;
import tn.esprit.edetech.simulationservice.repositories.SimulationTurnRepository;
import tn.esprit.edetech.simulationservice.services.SimulationService;

import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Supplier;

@Service
@RequiredArgsConstructor
public class SimulationServiceImpl implements SimulationService {

    private static final long PREP_MINUTES = 2;

    private final SimulationSessionRepository sessionRepository;
    private final SimulationTurnRepository turnRepository;
    private final UserProgressClient userProgressClient;
    private final ExamContentClient examContentClient;
    private final RecordingClient recordingClient;
    private final SimulationProducer simulationProducer;

    @Override
    public SimulationResponse create(CreateSimulationRequest request) {
        if (request == null || request.userId() == null || request.userId().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "userId obligatoire");
        }

        UserDto user = call(() -> userProgressClient.getUser(request.userId()),
                "Utilisateur introuvable");

        TopicDto topic;
        if (request.topicId() != null) {
            topic = call(() -> examContentClient.getTopic(request.topicId()),
                    "Sujet introuvable");
        } else {
            String level = request.level() != null ? request.level() : "B1";
            topic = call(() -> examContentClient.getRandomTopic(level, user.language()),
                    "Aucun sujet disponible");
        }

        SimulationSession session = new SimulationSession();
        session.setUserKeycloakId(request.userId());
        session.setTopicId(topic.id());
        session.setTopicTitle(topic.title());
        session.setTopicPrompt(topic.prompt());
        session.setLevel(parseLevel(topic.level()));
        session.setLanguage(topic.language() != null ? topic.language() : user.language());
        session.setFormat(parseFormat(topic.format()));
        session.setStatus(SimulationStatus.PREPARING); // CREATED -> PREPARING
        session.setPrepEndsAt(LocalDateTime.now().plusMinutes(PREP_MINUTES));
        return toResponse(sessionRepository.save(session));
    }

    @Override
    public SimulationResponse getById(Long id) {
        return toResponse(findOrThrow(id));
    }

    @Override
    public List<SimulationResponse> getByUser(String userId) {
        return sessionRepository.findByUserKeycloakId(userId).stream()
                .map(this::toResponse).toList();
    }

    @Override
    public TurnResponse submitAnswer(Long id, SubmitAnswerRequest request) {
        SimulationSession session = findOrThrow(id);

        if (session.getStatus() != SimulationStatus.PREPARING
                && session.getStatus() != SimulationStatus.IN_PROGRESS) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "La session n'accepte pas de réponse (statut " + session.getStatus() + ")");
        }
        if (request == null || request.audioId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "audioId obligatoire");
        }

        RecordingDto recording = call(() -> recordingClient.getRecording(request.audioId()),
                "Enregistrement introuvable");

        int order = (int) turnRepository.countBySessionId(session.getId()) + 1;

        SimulationTurn turn = new SimulationTurn();
        turn.setSession(session);
        turn.setTurnOrder(order);
        turn.setRole(TurnRole.STUDENT);
        turn.setAudioId(request.audioId());
        turn.setContent(recording.transcript());
        turn.setCreatedAt(LocalDateTime.now());
        turn = turnRepository.save(turn);

        if (session.getStartedAt() == null) {
            session.setStartedAt(LocalDateTime.now());
        }
        session.setStatus(SimulationStatus.IN_PROGRESS);
        sessionRepository.save(session);

        // TODO étape 3 : appeler Gemini et enregistrer le tour EXAMINER (order + 1)
        return new TurnResponse(turn.getId(), turn.getTurnOrder(), turn.getAudioId(),
                turn.getContent(), null);
    }

    @Override
    public SimulationResponse pause(Long id) {
        SimulationSession session = findOrThrow(id);
        requireStatus(session, SimulationStatus.IN_PROGRESS);
        session.setStatus(SimulationStatus.PAUSED);
        return toResponse(sessionRepository.save(session));
    }

    @Override
    public SimulationResponse resume(Long id) {
        SimulationSession session = findOrThrow(id);
        requireStatus(session, SimulationStatus.PAUSED);
        session.setStatus(SimulationStatus.IN_PROGRESS);
        return toResponse(sessionRepository.save(session));
    }

    @Override
    public SimulationResponse finish(Long id) {
        SimulationSession session = findOrThrow(id);
        requireStatus(session, SimulationStatus.IN_PROGRESS, SimulationStatus.PAUSED);
        session.setStatus(SimulationStatus.FINISHED);
        session.setEndedAt(LocalDateTime.now());
        SimulationSession saved = sessionRepository.save(session);
        // étape 4 : publier SimulationFinished dans RabbitMQ
        simulationProducer.envoyerSimulationTerminee(
                saved.getUserKeycloakId(),
                1L, // id de certification provisoire
                saved.getOverallScore() != null ? saved.getOverallScore() : 0.0);
        return toResponse(saved);
    }

    // ---------- utilitaires ----------

    private SimulationSession findOrThrow(Long id) {
        return sessionRepository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Simulation introuvable : " + id));
    }

    private void requireStatus(SimulationSession session, SimulationStatus... allowed) {
        for (SimulationStatus s : allowed) {
            if (session.getStatus() == s) return;
        }
        throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Action impossible en statut " + session.getStatus());
    }

    private <T> T call(Supplier<T> action, String notFoundMessage) {
        try {
            return action.get();
        } catch (FeignException.NotFound e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, notFoundMessage);
        } catch (FeignException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Service externe indisponible");
        }
    }

    private CEFRLevel parseLevel(String value) {
        try {
            return value == null ? null : CEFRLevel.valueOf(value.toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private ExamFormat parseFormat(String value) {
        try {
            return value == null ? null : ExamFormat.valueOf(value.toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private SimulationResponse toResponse(SimulationSession s) {
        return new SimulationResponse(
                s.getId(), s.getUserKeycloakId(), s.getTopicId(), s.getTopicTitle(),
                s.getLevel() != null ? s.getLevel().name() : null,
                s.getLanguage(),
                s.getFormat() != null ? s.getFormat().name() : null,
                s.getStatus().name(),
                s.getPrepEndsAt(), s.getStartedAt(), s.getEndedAt());
    }
}
