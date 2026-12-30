package tn.esprit.edetech.simulationservice.events;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import tn.esprit.edetech.simulationservice.Config.RabbitConfig;
import tn.esprit.edetech.simulationservice.entities.SimulationSession;

import java.util.List;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class SimulationEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    /**
     * Publication de l'événement SimulationFinished
     * vers RabbitMQ.
     */
    public void publishSimulationFinished(
            SimulationSession session,
            List<Long> audioIds
    ) {

        SimulationFinishedEvent event =
                new SimulationFinishedEvent(

                        UUID.randomUUID().toString(),

                        session.getId(),

                        session.getUserKeycloakId(),

                        session.getTopicId(),

                        session.getTopicTitle(),

                        session.getTopicPrompt(),

                        session.getLevel() != null
                                ? session.getLevel().name()
                                : null,

                        session.getLanguage(),

                        audioIds,

                        session.getEndedAt()
                );

        try {

            rabbitTemplate.convertAndSend(
                    RabbitConfig.EXCHANGE,
                    RabbitConfig.SIMULATION_FINISHED_KEY,
                    event
            );

            log.info(
                    "SimulationFinished publie "
                            + "[simulationId={}, topicId={}, "
                            + "topicTitle={}, level={}, "
                            + "language={}, audios={}]",
                    session.getId(),
                    session.getTopicId(),
                    session.getTopicTitle(),
                    session.getLevel(),
                    session.getLanguage(),
                    audioIds.size()
            );

        } catch (AmqpException ex) {

            log.error(
                    "Publication de SimulationFinished impossible "
                            + "[simulationId={}]",
                    session.getId(),
                    ex
            );
        }
    }
}