package tn.esprit.edetech.simulationservice.producer;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

@Service
public class SimulationProducer {

    private final RabbitTemplate rabbitTemplate;

    public SimulationProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void envoyerSimulationTerminee(String userKeycloakId, Long certificationId, Double score) {
        String message = userKeycloakId + ";" + certificationId + ";" + score;
        rabbitTemplate.convertAndSend("simulationFinishedQueue", message);
        System.out.println("Simulation envoyée à RabbitMQ : " + message);
    }
}
