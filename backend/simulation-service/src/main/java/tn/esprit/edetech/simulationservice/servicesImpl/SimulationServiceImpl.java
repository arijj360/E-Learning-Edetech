package tn.esprit.edetech.simulationservice.servicesImpl;

import feign.FeignException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.edetech.simulationservice.dto.*;
import tn.esprit.edetech.simulationservice.entities.*;
import tn.esprit.edetech.simulationservice.events.SimulationEventPublisher;
import tn.esprit.edetech.simulationservice.feignclients.ExamContentClient;
import tn.esprit.edetech.simulationservice.feignclients.RecordingClient;
import tn.esprit.edetech.simulationservice.feignclients.UserProgressClient;
import tn.esprit.edetech.simulationservice.repositories.SimulationSessionRepository;
import tn.esprit.edetech.simulationservice.repositories.SimulationTurnRepository;
import tn.esprit.edetech.simulationservice.services.SimulationService;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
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

    private final SimulationEventPublisher eventPublisher;

    // =====================================================
    // CREATION D'UNE SIMULATION
    // =====================================================

    @Override
    public SimulationResponse create(CreateSimulationRequest request) {

        if (request == null
                || request.userId() == null
                || request.userId().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "userId obligatoire"
            );
        }

        String userId = request.userId().trim();
        UserDto user = call(() -> userProgressClient.getUser(userId),
                "Utilisateur introuvable");
        if (user == null || user.userId() == null || user.userId().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "Identifiant absent de la réponse User Progress");
        }

        String language = firstValue(request.language(), user.language(), "en")
                .toLowerCase(Locale.ROOT);
        TopicDto topic;
        if (request.topicId() != null) {
            topic = call(() -> examContentClient.getTopic(request.topicId()),
                    "Sujet introuvable");
        } else {
            String level = firstValue(request.level(), user.targetLevel(), "B1")
                    .toUpperCase(Locale.ROOT);
            if (parseLevel(level) == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Niveau CECRL invalide");
            }
            topic = call(() -> examContentClient.getRandomTopic(level, language),
                    "Aucun sujet disponible");
        }

        if (topic == null || topic.id() == null || parseLevel(topic.level()) == null) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "Sujet ou niveau invalide reçu de Exam Content");
        }
        SimulationSession session = new SimulationSession();
        session.setUserKeycloakId(userId);
        session.setTopicId(topic.id());
        session.setTopicTitle(topic.title());
        session.setTopicPrompt(topic.prompt());
        session.setLevel(parseLevel(topic.level()));
        session.setLanguage(firstValue(topic.language(), language, "en")
                .toLowerCase(Locale.ROOT));

        session.setFormat(parseFormat(topic.format()));
        GridDTO grid = call(() -> examContentClient.getGrid(
                session.getLevel().name(), session.getLanguage()), "Grille introuvable");
        if (grid == null || grid.id() == null || grid.niveau() != session.getLevel()
                || !session.getLanguage().equalsIgnoreCase(grid.langue())) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Grille incoherente");
        }
        session.setStatus(SimulationStatus.PREPARING);

        session.setPrepEndsAt(
                LocalDateTime.now().plusMinutes(PREP_MINUTES)
        );

        return toResponse(sessionRepository.save(session), grid);
    }

    // =====================================================
    // CONSULTER UNE SIMULATION
    // =====================================================

    @Override
    public SimulationResponse getById(Long id) {

        return toResponse(findOrThrow(id));
    }

    // =====================================================
    // CONSULTER LES SIMULATIONS D'UN UTILISATEUR
    // =====================================================

    @Override
    public List<SimulationResponse> getByUser(String userId) {

        return sessionRepository
                .findByUserKeycloakId(userId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // =====================================================
    // SOUMETTRE UNE REPONSE AUDIO
    // =====================================================

    @Override
    public TurnResponse submitAnswer(
            Long id,
            SubmitAnswerRequest request
    ) {

        SimulationSession session = findOrThrow(id);

        // Vérification du statut de la simulation
        requireStatus(
                session,
                SimulationStatus.PREPARING,
                SimulationStatus.IN_PROGRESS
        );

        // Vérification de l'identifiant audio
        if (request == null
                || request.audioId() == null
                || request.audioId() <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "audioId obligatoire et positif"
            );
        }

        // 1. Vérifier l'existence de l'enregistrement
        // Communication synchrone OpenFeign
        RecordingDto recording = call(
                () -> recordingClient.getRecording(
                        request.audioId()
                ),
                "Enregistrement introuvable"
        );

        if (recording == null
                || !Objects.equals(
                recording.id(),
                request.audioId()
        )) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Réponse invalide du service d'enregistrement"
            );
        }

        // 2. Récupérer la transcription Vosk
        TranscriptDto transcript = fetchTranscript(
                request.audioId()
        );

        // 3. Déterminer l'ordre de la réponse
        int order = (int) turnRepository
                .countBySessionId(session.getId()) + 1;

        // 4. Créer la réponse de l'étudiant
        SimulationTurn turn = new SimulationTurn();

        turn.setSession(session);
        turn.setTurnOrder(order);
        turn.setRole(TurnRole.STUDENT);
        turn.setAudioId(request.audioId());

        // Sauvegarde du texte réel de la transcription
        turn.setContent(transcript.text());

        turn.setCreatedAt(LocalDateTime.now());

        turn = turnRepository.save(turn);

        // 5. Démarrer la simulation si nécessaire
        if (session.getStartedAt() == null) {

            session.setStartedAt(LocalDateTime.now());
        }

        session.setStatus(SimulationStatus.IN_PROGRESS);

        sessionRepository.save(session);

        // TODO : générer la réponse de l'examinateur IA

        return new TurnResponse(
                turn.getId(),
                turn.getTurnOrder(),
                turn.getAudioId(),
                turn.getContent(),
                null
        );
    }

    // =====================================================
    // METTRE EN PAUSE
    // =====================================================

    @Override
    public SimulationResponse pause(Long id) {

        SimulationSession session = findOrThrow(id);

        requireStatus(
                session,
                SimulationStatus.IN_PROGRESS
        );

        session.setStatus(SimulationStatus.PAUSED);

        return toResponse(sessionRepository.save(session));
    }

    // =====================================================
    // REPRENDRE UNE SIMULATION
    // =====================================================

    @Override
    public SimulationResponse resume(Long id) {

        SimulationSession session = findOrThrow(id);

        requireStatus(
                session,
                SimulationStatus.PAUSED
        );

        session.setStatus(SimulationStatus.IN_PROGRESS);

        return toResponse(sessionRepository.save(session));
    }

    // =====================================================
    // TERMINER UNE SIMULATION ET PUBLIER VERS RABBITMQ
    // =====================================================

    @Override
    public SimulationResponse finish(Long id) {

        SimulationSession session = findOrThrow(id);

        requireStatus(
                session,
                SimulationStatus.IN_PROGRESS,
                SimulationStatus.PAUSED
        );

        session.setStatus(SimulationStatus.FINISHED);

        session.setEndedAt(LocalDateTime.now());

        SimulationSession saved = sessionRepository.save(session);

        // Récupérer les identifiants des réponses audio
        List<Long> audioIds = turnRepository
                .findBySessionIdAndRoleOrderByTurnOrderAsc(
                        saved.getId(),
                        TurnRole.STUDENT
                )
                .stream()
                .map(SimulationTurn::getAudioId)
                .filter(Objects::nonNull)
                .toList();

        // Communication asynchrone RabbitMQ
        eventPublisher.publishSimulationFinished(
                saved,
                audioIds
        );

        return toResponse(saved);
    }

    // =====================================================
    // RECUPERATION DE LA TRANSCRIPTION
    // =====================================================

    private TranscriptDto fetchTranscript(Long audioId) {

        TranscriptDto transcript;

        try {

            transcript = recordingClient.getTranscript(audioId);

        } catch (FeignException.NotFound e) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Transcription introuvable"
            );

        } catch (FeignException.Conflict e) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Transcription pas encore disponible"
            );

        } catch (FeignException e) {

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Service de transcription indisponible"
            );
        }

        if (transcript == null
                || transcript.text() == null
                || transcript.text().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Transcription vide ou en cours de traitement"
            );
        }

        if (!Objects.equals(
                transcript.recordingId(),
                audioId
        )) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "La transcription ne correspond pas à l'audio"
            );
        }

        return transcript;
    }

    // =====================================================
    // RECHERCHER UNE SIMULATION
    // =====================================================

    private SimulationSession findOrThrow(Long id) {

        return sessionRepository.findById(id)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Simulation introuvable : " + id
                        )
                );
    }

    // =====================================================
    // VERIFICATION DES STATUTS
    // =====================================================

    private void requireStatus(
            SimulationSession session,
            SimulationStatus... allowed
    ) {

        for (SimulationStatus status : allowed) {

            if (session.getStatus() == status) {
                return;
            }
        }

        throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Action impossible en statut "
                        + session.getStatus()
        );
    }

    // =====================================================
    // GESTION DES ERREURS OPENFEIGN
    // =====================================================

    private <T> T call(
            Supplier<T> action,
            String notFoundMessage
    ) {

        try {

            return action.get();

        } catch (FeignException.NotFound e) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    notFoundMessage
            );

        } catch (FeignException e) {

            HttpStatus status = switch (e.status()) {
                case 401 -> HttpStatus.UNAUTHORIZED;
                case 403 -> HttpStatus.FORBIDDEN;
                case -1, 503, 504 -> HttpStatus.SERVICE_UNAVAILABLE;
                default -> HttpStatus.BAD_GATEWAY;
            };
            throw new ResponseStatusException(status, "Echec de l'appel externe", e);
        }
    }

    // =====================================================
    // CONVERSION DU NIVEAU
    // =====================================================

    private static String firstValue(String preferred, String alternative, String fallback) {
        if (preferred != null && !preferred.isBlank()) return preferred.trim();
        if (alternative != null && !alternative.isBlank()) return alternative.trim();
        return fallback;
    }

    private CEFRLevel parseLevel(String value) {

        try {

            return value == null
                    ? null
                    : CEFRLevel.valueOf(value.trim().toUpperCase(Locale.ROOT));

        } catch (IllegalArgumentException e) {

            return null;
        }
    }

    // =====================================================
    // CONVERSION DU FORMAT
    // =====================================================

    private ExamFormat parseFormat(String value) {

        try {

            return value == null
                    ? null
                    : ExamFormat.valueOf(value.toUpperCase());

        } catch (IllegalArgumentException e) {

            return null;
        }
    }

    // =====================================================
    // CONVERSION ENTITY VERS DTO
    // =====================================================

    private SimulationResponse toResponse(SimulationSession s) {
        return toResponse(s, null);
    }

    private SimulationResponse toResponse(SimulationSession s, GridDTO grid) {

        return new SimulationResponse(
                s.getId(),
                s.getUserKeycloakId(),
                s.getTopicId(),
                s.getTopicTitle(),

                s.getLevel() != null
                        ? s.getLevel().name()
                        : null,

                s.getLanguage(),

                s.getFormat() != null
                        ? s.getFormat().name()
                        : null,

                s.getStatus().name(),
                s.getPrepEndsAt(),
                s.getStartedAt(),
                s.getEndedAt(), grid
        );
    }
}
