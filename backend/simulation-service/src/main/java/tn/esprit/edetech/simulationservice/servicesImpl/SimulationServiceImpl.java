package tn.esprit.edetech.simulationservice.servicesImpl;

import feign.RetryableException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.edetech.simulationservice.client.ExamContentClient;
import tn.esprit.edetech.simulationservice.dto.GridDTO;
import tn.esprit.edetech.simulationservice.dto.SimulationResponse;
import tn.esprit.edetech.simulationservice.dto.StartSimulationRequest;
import tn.esprit.edetech.simulationservice.dto.TopicDTO;
import tn.esprit.edetech.simulationservice.entities.SimulationSession;
import tn.esprit.edetech.simulationservice.entities.SimulationStatus;
import tn.esprit.edetech.simulationservice.repositories.SimulationSessionRepository;
import tn.esprit.edetech.simulationservice.services.SimulationService;

@Service
@RequiredArgsConstructor
public class SimulationServiceImpl implements SimulationService {

    private final ExamContentClient examContentClient;
    private final SimulationSessionRepository sessionRepository;

    @Override
    public String hello() {
        return "hello service simulation";
    }

    /** Pas de @Transactional : on ne garde pas de connexion BD ouverte pendant les appels HTTP. */
    @Override
    public SimulationResponse start(StartSimulationRequest request) {
        TopicDTO topic;
        GridDTO grid;
        try {
            topic = examContentClient.getRandomTopic(request.level(), request.language());
            grid = examContentClient.getGrid(request.level(), request.language());
        } catch (RetryableException e) {
            // Connexion refusee ou delai depasse
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "exam-content-service est indisponible", e);
        }

        SimulationSession session = new SimulationSession();
        session.setTopicId(topic.id());
        session.setTopicTitle(topic.title());
        session.setTopicPrompt(topic.prompt());
        session.setLevel(topic.level());
        session.setLanguage(topic.language());
        session.setFormat(topic.examFormat());
        session.setStatus(SimulationStatus.CREATED);
        return SimulationResponse.from(sessionRepository.save(session), grid);
    }
}
