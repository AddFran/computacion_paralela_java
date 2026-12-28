package com.zesko.paralela.worker;

import com.zesko.paralela.messaging.RabbitMQConfig;
import com.zesko.paralela.messaging.TaskMessage;
import com.zesko.paralela.messaging.TaskResultMessage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.core.MessagePostProcessor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class WorkerTaskListenerTest {

    @Test
    void debeProcesarXmlYPublicarTaskResultMessageEnColaDeResultados(@TempDir Path tempDir) throws Exception {
        Path xml = tempDir.resolve("comprobante-000001.xml");
        Files.writeString(xml, """
                <?xml version="1.0" encoding="UTF-8"?>
                <comprobante>
                    <id>CMP-000001</id>
                    <numeroComprobante>F0001-00000001</numeroComprobante>
                    <emisor>Empresa ABC S.A.C.</emisor>
                    <cliente>Comercial Andina S.R.L.</cliente>
                    <fecha>2026-06-26</fecha>
                    <montoTotal>16704.10</montoTotal>
                </comprobante>
                """, StandardCharsets.UTF_8);

        RabbitTemplate rabbitTemplate = mock(RabbitTemplate.class);
        WorkerTaskListener listener = new WorkerTaskListener(rabbitTemplate);
        ReflectionTestUtils.setField(listener, "dataDir", tempDir.toString());

        TaskMessage tarea = new TaskMessage("task-123", "comprobante-000001", "/ruta/inexistente/comprobante-000001.xml");
        listener.procesarTarea(tarea);

        ArgumentCaptor<TaskResultMessage> captor = ArgumentCaptor.forClass(TaskResultMessage.class);
        verify(rabbitTemplate, times(1)).convertAndSend(
                eq(RabbitMQConfig.RESULT_EXCHANGE_NAME),
                eq(RabbitMQConfig.RESULT_ROUTING_KEY),
                captor.capture(),
                any(MessagePostProcessor.class)
        );

        TaskResultMessage enviado = captor.getValue();
        assertEquals("task-123", enviado.getTaskId());
        assertEquals("CMP-000001", enviado.getIdComprobante());
        assertTrue(enviado.isExitoso());
        assertEquals("Comprobante procesado correctamente", enviado.getMensaje());
        assertEquals(0, new BigDecimal("16704.10").compareTo(enviado.getMontoTotal()));
    }
}
