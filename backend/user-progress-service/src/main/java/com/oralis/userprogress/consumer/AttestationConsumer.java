package com.oralis.userprogress.consumer;

import com.oralis.userprogress.config.RabbitMQConfig;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;

@Service
public class AttestationConsumer {

    @RabbitListener(queues = RabbitMQConfig.ATTESTATION_QUEUE)
    public void recevoirNotification(String message) {
        System.out.println("===========================");
        System.out.println(" NOUVELLE ATTESTATION ");
        System.out.println(message);
        System.out.println("===========================");
    }
}