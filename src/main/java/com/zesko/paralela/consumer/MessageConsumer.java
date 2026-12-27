package com.zesko.paralela.consumer;

import com.zesko.paralela.messaging.config.RabbitMQConfig;
import com.zesko.paralela.messaging.dto.TaskMessage;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class MessageConsumer{
    // Escuchar la cola de tareas
    @RabbitListener(queues = RabbitMQConfig.QUEUE_NAME)
    public void recibirMensaje(TaskMessage mensaje) {
        System.out.println("--------------------------------");
        System.out.println("Mensaje recibido: " + mensaje.getTaskId());
        System.out.println("Contenido: " + mensaje.getContenido());
        System.out.println("Fecha: " + mensaje.getFechaCreacion());

        // Simular un procesamiento fallido
        if("ERROR".equalsIgnoreCase(mensaje.getContenido())){
            throw new RuntimeException("Error simulado durante el procesamiento");
        }

        // Simular procesamiento correcto
        System.out.println("Mensaje procesado correctamente");
        System.out.println("--------------------------------");
    }
}
