package com.zesko.paralela.master;

import com.zesko.paralela.messaging.TaskResultMessage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.*;

class TaskTrackerConcurrencyTest {

    @Test
    void debeGarantizarIdempotenciaAnteReentregasConcurrentes() throws Exception {
        TaskTracker tracker = new TaskTracker();
        int totalTareas = 500;
        List<String> taskIds = new ArrayList<>();

        for (int i = 1; i <= totalTareas; i++) {
            String taskId = "task-" + i;
            taskIds.add(taskId);
            tracker.registrarTarea(taskId);
            tracker.marcarPublicada(taskId);
        }
        tracker.finalizarEnvioTareas();

        ExecutorService pool = Executors.newFixedThreadPool(8);
        CountDownLatch startLatch = new CountDownLatch(1);
        List<Future<Boolean>> futures = new ArrayList<>();

        // Enviamos cada resultado 3 veces desde hilos concurrentes (simulando reentregas de RabbitMQ)
        for (int intento = 0; intento < 3; intento++) {
            for (int i = 1; i <= totalTareas; i++) {
                final int idx = i;
                futures.add(pool.submit(() -> {
                    startLatch.await();
                    String idComp = String.format("CMP-%06d", idx);
                    TaskResultMessage msg = new TaskResultMessage(
                            "task-" + idx,
                            idComp,
                            idx % 10 != 0,
                            idx % 10 != 0 ? "Comprobante procesado correctamente" : "Error simulado",
                            new BigDecimal("100.50")
                    );
                    return tracker.registrarResultado(msg);
                }));
            }
        }

        startLatch.countDown();
        int aceptados = 0;
        for (Future<Boolean> f : futures) {
            if (Boolean.TRUE.equals(f.get())) {
                aceptados++;
            }
        }
        pool.shutdown();

        assertEquals(totalTareas, aceptados, "Cada tarea debe aceptarse exactamente una vez");
        assertEquals(totalTareas, tracker.getTotalResultados());
        assertEquals(450, tracker.getExitosas());
        assertEquals(50, tracker.getFallidas());
        assertEquals(0, tracker.getPendientes());
        assertEquals(totalTareas * 2, tracker.getDuplicadosIgnorados());
        assertTrue(tracker.todasCompletadas());
    }

    @Test
    void debeEvitarConsolidacionPrematuraYConsolidarAlCerrarLote(@TempDir Path tempDir) throws Exception {
        TaskTracker tracker = new TaskTracker();
        ResultConsolidator consolidator = new ResultConsolidator(tracker);
        ReflectionTestUtils.setField(consolidator, "resultsDir", tempDir.toString());

        tracker.registrarTarea("t1");
        tracker.marcarPublicada("t1");
        tracker.registrarResultado(new TaskResultMessage(
                "t1", "CMP-000001", true, "Comprobante procesado correctamente", new BigDecimal("250.00")
        ));

        // El lote aún no está cerrado -> no debe consolidar
        consolidator.consolidarSiCompleto();
        Path csv = tempDir.resolve("resultados_distribuidos.csv");
        assertFalse(Files.exists(csv), "No debe consolidar antes de finalizarEnvioTareas()");

        // Al cerrar el lote y llamar consolidarSiCompleto(), debe consolidar exactamente una vez
        tracker.finalizarEnvioTareas();
        consolidator.consolidarSiCompleto();
        consolidator.consolidarSiCompleto();

        assertTrue(Files.exists(csv));
        List<String> lines = Files.readAllLines(csv);
        assertEquals(2, lines.size());
        assertEquals("idComprobante,exitoso,mensaje,montoTotal", lines.get(0));
        assertEquals("\"CMP-000001\",true,\"Comprobante procesado correctamente\",250.00", lines.get(1));
    }
}
