package com.zesko.paralela.producer;

import com.zesko.paralela.messaging.config.RabbitMQConfig;
import com.zesko.paralela.messaging.dto.TaskMessage;

import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import org.springframework.stereotype.Service;

@Service
public class MessageProducer {
    private final RabbitTemplate rabbitTemplate;

    // Inyección de dependencias
    public MessageProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate=rabbitTemplate;
    }

    // Publicar un mensaje
    public void enviarMensaje(TaskMessage mensaje) {
        rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE_NAME,RabbitMQConfig.ROUTING_KEY,mensaje,
            message -> {
                // Mensaje persistente
                message.getMessageProperties().setDeliveryMode(MessageDeliveryMode.PERSISTENT);
                return message;
            }
        );

        System.out.println("Mensaje enviado: " + mensaje.getTaskId());
    }
}
