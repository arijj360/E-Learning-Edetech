package tn.esprit.spring.examcontentservice.consumer;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;
import tn.esprit.spring.examcontentservice.config.RabbitMQConfig;

@Service
public class TopicConsumer {

    @RabbitListener(queues = RabbitMQConfig.QUEUE_NAME)
    public void receiveMessage(String message) {
        System.out.println("Notification recu depuis RabbitMQ : " + message);
    }
}
