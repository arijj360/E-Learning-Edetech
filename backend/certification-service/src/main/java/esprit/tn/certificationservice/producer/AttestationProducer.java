package esprit.tn.certificationservice.producer;

import esprit.tn.certificationservice.config.RabbitMQConfig;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

@Service
public class AttestationProducer {

    private final RabbitTemplate rabbitTemplate;

    public AttestationProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void envoyerNotification(String message) {
        rabbitTemplate.convertAndSend(RabbitMQConfig.ATTESTATION_QUEUE, message);
        System.out.println("Notification envoyée à RabbitMQ : " + message);
    }
}