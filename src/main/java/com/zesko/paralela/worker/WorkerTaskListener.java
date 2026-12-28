package com.zesko.paralela.worker;

import com.zesko.paralela.messaging.RabbitMQConfig;
import com.zesko.paralela.messaging.TaskMessage;
import com.zesko.paralela.messaging.TaskResultMessage;
import com.zesko.paralela.model.Resultado;
import com.zesko.paralela.processing.ComprobanteProcessor;

import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.concurrent.atomic.AtomicInteger;

@Component
@Profile("worker")
public class WorkerTaskListener {

    private final RabbitTemplate rabbitTemplate;
    private final ComprobanteProcessor comprobanteProcessor;
    private final AtomicInteger procesados = new AtomicInteger(0);
    private final String workerId;

    @Value("${app.data.dir:data/comprobantes/lote-16396749848212716628}")
    private String dataDir = "data/comprobantes/lote-16396749848212716628";

    @Value("${app.worker.delay-ms:0}")
    private long delayMs = 0L;

    public WorkerTaskListener(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
        this.comprobanteProcessor = new ComprobanteProcessor();
        String host = System.getenv("HOSTNAME");
        this.workerId = (host != null && !host.isBlank()) ? host : "worker-local";
    }

    @RabbitListener(queues = RabbitMQConfig.QUEUE_NAME)
    public void procesarTarea(TaskMessage tarea) {
        if (tarea == null || tarea.getTaskId() == null) {
            throw new IllegalArgumentException("Tarea nula o sin taskId");
        }

        if (delayMs > 0) {
            try {
                Thread.sleep(delayMs);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Worker interrumpido durante el procesamiento", e);
            }
        }

        File archivoXml = resolverArchivo(tarea.getRutaArchivo());
        Resultado resultado = comprobanteProcessor.procesar(archivoXml);

        String idComprobante = resultado.getIdComprobante();
        if (idComprobante == null || idComprobante.isBlank()) {
            idComprobante = tarea.getComprobanteId();
        }

        TaskResultMessage respuesta = new TaskResultMessage(
                tarea.getTaskId(),
                idComprobante,
                resultado.getExitoso(),
                resultado.getMensaje(),
                resultado.getMontoTotal()
        );

        rabbitTemplate.convertAndSend(
                RabbitMQConfig.RESULT_EXCHANGE_NAME,
                RabbitMQConfig.RESULT_ROUTING_KEY,
                respuesta,
                message -> {
                    message.getMessageProperties().setDeliveryMode(MessageDeliveryMode.PERSISTENT);
                    return message;
                }
        );

        int count = procesados.incrementAndGet();
        if (count <= 3 || count % 500 == 0) {
            System.out.printf("[%s] Procesadas: %d | Último comprobante: %s (exitoso=%s)%n",
                    workerId, count, idComprobante, resultado.getExitoso());
        }
    }

    private File resolverArchivo(String rutaOriginal) {
        if (rutaOriginal != null && !rutaOriginal.isBlank()) {
            Path directa = Paths.get(rutaOriginal);
            if (Files.exists(directa)) {
                return directa.toFile();
            }

            Path soloNombre = directa.getFileName();
            if (soloNombre != null) {
                Path enDataDir = Paths.get(dataDir).resolve(soloNombre);
                if (Files.exists(enDataDir)) {
                    return enDataDir.toFile();
                }
            }
        }
        return new File(rutaOriginal != null ? rutaOriginal : "");
    }
}
