package com.zesko.paralela.messaging;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("messaging-demo")
public class MessageConsumer{
    // Escuchar la cola de tareas
    @RabbitListener(queues = RabbitMQConfig.QUEUE_NAME)
    public void recibirMensaje(TaskMessage mensaje) {
        System.out.println("--------------------------------");
        System.out.println("Mensaje recibido: " + mensaje.getTaskId());
        System.out.println("Contenido: " + mensaje.getComprobanteId());
        System.out.println("Fecha: " + mensaje.getRutaArchivo());

        // Simular un procesamiento fallido
        if("ERROR".equalsIgnoreCase(mensaje.getComprobanteId())){
            throw new RuntimeException("Error simulado durante el procesamiento");
        }

        // Simular procesamiento correcto
        System.out.println("Mensaje procesado correctamente");
        System.out.println("--------------------------------");
    }
}
