package com.zesko.paralela.messaging;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
@Profile("messaging-demo")
public class MessageDemoRunner implements CommandLineRunner{
    private final MessageProducer producer;

    public MessageDemoRunner(MessageProducer producer) {
        this.producer = producer;
    }

    @Override
    public void run(String... args) {
        System.out.println("Iniciando prueba de RabbitMQ...");

        // Mensaje 1
        TaskMessage mensaje1 = new TaskMessage(
                "TASK-001",
                "Primer mensaje de prueba",
                LocalDateTime.now().toString()
        );

        // Mensaje 2
        TaskMessage mensaje2 = new TaskMessage(
                "TASK-002",
                "Segundo mensaje de prueba",
                LocalDateTime.now().toString()
        );

        // Mensaje 3
        TaskMessage mensaje3 = new TaskMessage(
                "TASK-003",
                "Tercer mensaje de prueba",
                LocalDateTime.now().toString()
        );

        TaskMessage mensaje4 = new TaskMessage(
                "TASK-004",
                "ERROR",
                LocalDateTime.now().toString()
        );

        // Enviar mensajes
        producer.enviarMensaje(mensaje1);
        producer.enviarMensaje(mensaje2);
        producer.enviarMensaje(mensaje3);
        producer.enviarMensaje(mensaje4);
        System.out.println("Prueba finalizada.");
    }
}
