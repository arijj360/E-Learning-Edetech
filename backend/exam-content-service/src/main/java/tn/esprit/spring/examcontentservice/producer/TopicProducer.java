package tn.esprit.spring.examcontentservice.producer;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import tn.esprit.spring.examcontentservice.config.RabbitMQConfig;
import tn.esprit.spring.examcontentservice.metrics.ExamContentMetrics;

@Service
public class TopicProducer {

    private final RabbitTemplate rabbitTemplate;
    private final ExamContentMetrics metrics;

    public TopicProducer(RabbitTemplate rabbitTemplate, ExamContentMetrics metrics) {
        this.rabbitTemplate = rabbitTemplate;
        this.metrics = metrics;
    }

    public void sendTopicCreated(String message) {
        rabbitTemplate.convertAndSend(RabbitMQConfig.QUEUE_NAME, message);
        metrics.messageSent();
        System.out.println("Notification envoyee a RabbitMQ : " + message);
    }
}
