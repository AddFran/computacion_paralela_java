package com.zesko.paralela.master;

import com.zesko.paralela.messaging.TaskResultMessage;

import org.springframework.stereotype.Component;

import java.io.BufferedWriter;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

@Component
public class ResultConsolidator {

    private final TaskTracker taskTracker;

    private final AtomicBoolean consolidacionRealizada =
            new AtomicBoolean(false);

    public ResultConsolidator(TaskTracker taskTracker) {
        this.taskTracker = taskTracker;
    }

    public synchronized void consolidarSiCompleto() {

        if (!taskTracker.todasCompletadas()) {
            return;
        }

        if (!consolidacionRealizada.compareAndSet(false, true)) {
            return;
        }

        try {
            guardarResultados();
            mostrarResumen();

        } catch (IOException e) {
            // Permite volver a intentar la consolidación si falla el archivo.
            consolidacionRealizada.set(false);
            throw new RuntimeException(
                    "Error al consolidar los resultados", e);
        }
    }

    private void guardarResultados() throws IOException {

        Path directorio = Paths.get("results");
        Files.createDirectories(directorio);

        Path archivo = directorio.resolve(
                "resultados_distribuidos.csv");

        List<TaskResultMessage> resultados =
                taskTracker.getResultados();

        try (BufferedWriter writer = Files.newBufferedWriter(
                archivo,
                StandardCharsets.UTF_8)) {

            writer.write(
                    "idComprobante,exitoso,mensaje,montoTotal");
            writer.newLine();

            for (TaskResultMessage resultado : resultados) {

                writer.write(escaparCSV(
                        resultado.getIdComprobante()));
                writer.write(",");

                writer.write(
                        Boolean.toString(resultado.isExitoso()));
                writer.write(",");

                writer.write(escaparCSV(resultado.getMensaje()));
                writer.write(",");

                BigDecimal monto = resultado.getMontoTotal();

                writer.write(
                        monto == null ? "" : monto.toPlainString());

                writer.newLine();
            }
        }

        System.out.println(
                "Resultados distribuidos guardados en: "
                + archivo.toAbsolutePath());
    }

    private String escaparCSV(String valor) {

        if (valor == null) {
            return "";
        }

        return "\"" + valor.replace("\"", "\"\"") + "\"";
    }

    private void mostrarResumen() {

        System.out.println();
        System.out.println("==================================");
        System.out.println("   CONSOLIDACIÓN FINALIZADA");
        System.out.println("==================================");
        System.out.println(
                "Total de tareas: " + taskTracker.getTotalTareas());
        System.out.println(
                "Resultados recibidos: "
                + taskTracker.getTotalResultados());
        System.out.println(
                "Procesadas exitosamente: "
                + taskTracker.getExitosas());
        System.out.println(
                "Procesadas con error: "
                + taskTracker.getFallidas());
        System.out.println(
                "Pendientes: " + taskTracker.getPendientes());
        System.out.println("==================================");
    }
}