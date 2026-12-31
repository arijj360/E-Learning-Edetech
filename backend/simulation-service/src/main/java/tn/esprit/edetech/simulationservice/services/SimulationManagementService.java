package tn.esprit.edetech.simulationservice.services;

import feign.FeignException;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.edetech.simulationservice.dto.TopicDto;
import tn.esprit.edetech.simulationservice.entities.*;
import tn.esprit.edetech.simulationservice.feignclients.ExamContentClient;
import tn.esprit.edetech.simulationservice.repositories.SimulationSessionRepository;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

@Service
public class SimulationManagementService {
    private final SimulationSessionRepository sessions;
    private final ExamContentClient topics;
    private final EntityManager em;

    public SimulationManagementService(SimulationSessionRepository sessions,
                                       ExamContentClient topics, EntityManager em) {
        this.sessions = sessions;
        this.topics = topics;
        this.em = em;
    }

    public record TopicChange(Long topicId) {}
    public record TurnView(Long turnId, int turnOrder, String role, Long audioId,
                           String content, LocalDateTime createdAt) {}

    @Transactional(readOnly = true)
    public List<TurnView> turns(Long id) {
        SimulationSession session = sessions.findById(id).orElseThrow(this::missing);
        return session.getTurns().stream()
                .sorted(Comparator.comparingInt(SimulationTurn::getTurnOrder)
                        .thenComparing(SimulationTurn::getId))
                .map(t -> new TurnView(t.getId(), t.getTurnOrder(),
                        t.getRole() == null ? null : t.getRole().name(),
                        t.getAudioId(), t.getContent(), t.getCreatedAt()))
                .toList();
    }

    @Transactional
    public void changeTopic(Long id, TopicChange request) {
        if (request == null || request.topicId() == null || request.topicId() < 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "topicId positif obligatoire");
        }
        if (!sessions.existsById(id)) throw missing();

        // Terminer l'appel distant avant de prendre le verrou d'ecriture.
        TopicDto topic;
        try {
            topic = topics.getTopic(request.topicId());
        } catch (FeignException.NotFound ex) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Sujet introuvable", ex);
        } catch (FeignException ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Exam Content indisponible", ex);
        }
        if (topic == null || !request.topicId().equals(topic.id())
                || blank(topic.title()) || blank(topic.level())
                || (topic.prompt() != null && topic.prompt().length() > 2000)) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Sujet incomplet ou invalide");
        }
        CEFRLevel level;
        ExamFormat format;
        try {
            level = CEFRLevel.valueOf(topic.level().trim().toUpperCase(Locale.ROOT));
            format = blank(topic.format()) ? null
                    : ExamFormat.valueOf(topic.format().trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Niveau ou format inconnu", ex);
        }
        SimulationSession session = editable(id);
        session.setTopicId(topic.id());
        session.setTopicTitle(topic.title());
        session.setTopicPrompt(topic.prompt());
        session.setLevel(level);
        if (!blank(topic.language())) session.setLanguage(topic.language());
        session.setFormat(format);
        sessions.save(session);
    }

    @Transactional
    public void deleteEmpty(Long id) {
        sessions.delete(editable(id));
    }

    private SimulationSession editable(Long id) {
        SimulationSession session = em.find(SimulationSession.class, id, LockModeType.PESSIMISTIC_WRITE);
        if (session == null) throw missing();
        if ((session.getStatus() != SimulationStatus.CREATED
                && session.getStatus() != SimulationStatus.PREPARING)
                || session.getStartedAt() != null || session.getEndedAt() != null
                || !session.getTurns().isEmpty() || !session.getScores().isEmpty()
                || session.getOverallScore() != null || session.getEstimatedLevel() != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Seule une simulation vide et non commencee peut etre modifiee ou supprimee");
        }
        return session;
    }

    private boolean blank(String value) {
        return value == null || value.isBlank();
    }

    private ResponseStatusException missing() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Simulation introuvable");
    }
}
