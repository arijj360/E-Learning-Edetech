package tn.esprit.edetech.simulationservice.servicesImpl;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.edetech.simulationservice.dto.*;
import tn.esprit.edetech.simulationservice.entities.CEFRLevel;
import tn.esprit.edetech.simulationservice.entities.SimulationSession;
import tn.esprit.edetech.simulationservice.feignclients.ExamContentClient;
import tn.esprit.edetech.simulationservice.feignclients.UserProgressClient;
import tn.esprit.edetech.simulationservice.repositories.SimulationSessionRepository;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ExamIntegrationTest {
    @Mock ExamContentClient exam;
    @Mock UserProgressClient users;
    @Mock SimulationSessionRepository sessions;
    @InjectMocks SimulationServiceImpl service;

    @Test
    void explicitTopicDeterminesGridAndPreservesPreparation() {
        when(users.getUser("6")).thenReturn(new UserDto("6", "LEARNER", "en"));
        when(exam.getTopic(3L)).thenReturn(new TopicDto(3L, "Hotel", "Prompt", "B1", "FR", "ROLE_PLAY"));
        GridDTO grid = new GridDTO(9L, CEFRLevel.B1, "FR", List.of(), List.of());
        when(exam.getGrid("B1", "fr")).thenReturn(grid);
        when(sessions.save(any(SimulationSession.class))).thenAnswer(i -> i.getArgument(0));
        SimulationResponse result = service.create(new CreateSimulationRequest("6", 3L, "B2", "en"));
        assertEquals(grid, result.grid());
        assertEquals("PREPARING", result.status());
        assertEquals("6", result.userId());
        assertNotNull(result.prepEndsAt());
    }

    @Test
    void wrongLanguageDoesNotCreateSession() {
        when(users.getUser("6")).thenReturn(new UserDto("6", "LEARNER", "en"));
        when(exam.getRandomTopic("B1", "en")).thenReturn(
                new TopicDto(3L, "Hotel", "Prompt", "B1", "en", "ROLE_PLAY"));
        when(exam.getGrid("B1", "en")).thenReturn(
                new GridDTO(9L, CEFRLevel.B1, "fr", List.of(), List.of()));
        ResponseStatusException e = assertThrows(ResponseStatusException.class, () ->
                service.create(new CreateSimulationRequest("6", null, "B1", "en")));
        assertEquals(502, e.getStatusCode().value());
        verifyNoInteractions(sessions);
    }
}
