package tn.esprit.spring.examcontentservice.consumer;

import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;
import tn.esprit.spring.examcontentservice.config.RabbitMQConfig;
import tn.esprit.spring.examcontentservice.metrics.ExamContentMetrics;

@Service
@RequiredArgsConstructor
public class TopicConsumer {

    private final ExamContentMetrics metrics;

    @RabbitListener(queues = RabbitMQConfig.QUEUE_NAME)
    public void receiveMessage(String message) {
        metrics.messageReceived();
        System.out.println("Notification recu depuis RabbitMQ : " + message);
    }
}
