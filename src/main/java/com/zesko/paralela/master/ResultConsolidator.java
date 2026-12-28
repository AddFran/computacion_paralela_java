package com.zesko.paralela.master;

import com.zesko.paralela.messaging.TaskResultMessage;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.BufferedWriter;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

@Component
public class ResultConsolidator {

    private final TaskTracker taskTracker;

    @Value("${app.results.dir:results}")
    private String resultsDir = "results";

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
            taskTracker.registrarFinConsolidacion();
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

        Path directorio = Paths.get(resultsDir);
        Files.createDirectories(directorio);

        Path archivoTemporal = directorio.resolve(
                "resultados_distribuidos.csv.tmp");
        Path archivo = directorio.resolve(
                "resultados_distribuidos.csv");

        List<TaskResultMessage> resultados =
                taskTracker.getResultados();

        try (BufferedWriter writer = Files.newBufferedWriter(
                archivoTemporal,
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

        Files.move(archivoTemporal, archivo, StandardCopyOption.REPLACE_EXISTING);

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
        System.out.println(
                "Duplicados ignorados: " + taskTracker.getDuplicadosIgnorados());

        double tiempoTotal = taskTracker.getTiempoTotalSegundos();
        int total = taskTracker.getTotalTareas();
        double throughput = tiempoTotal > 0 ? total / tiempoTotal : 0.0;
        System.out.printf("Tiempo total distribuido (Tp): %.4f segundos%n", tiempoTotal);
        System.out.printf("Throughput distribuido: %.2f comprobantes/segundo%n", throughput);
        System.out.println("==================================");
    }

    public synchronized void consolidarParcialPorCierre(String motivo) {
        if (consolidacionRealizada.get() || taskTracker.getTotalResultados() == 0) {
            return;
        }
        System.err.printf(
                "Consolidando por contingencia (%s): %s%n",
                motivo,
                taskTracker.resumenDiagnostico()
        );
        if (!consolidacionRealizada.compareAndSet(false, true)) {
            return;
        }
        try {
            taskTracker.registrarFinConsolidacion();
            guardarResultados();
            mostrarResumen();
        } catch (IOException e) {
            consolidacionRealizada.set(false);
            throw new RuntimeException(
                    "Error al consolidar resultados por contingencia", e);
        }
    }

}