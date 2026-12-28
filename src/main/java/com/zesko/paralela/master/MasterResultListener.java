package com.zesko.paralela.master;

import com.zesko.paralela.messaging.TaskResultMessage;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("master")
public class MasterResultListener {

    private final TaskTracker taskTracker;
    private final ResultConsolidator resultConsolidator;

    public MasterResultListener(
            TaskTracker taskTracker,
            ResultConsolidator resultConsolidator) {

        this.taskTracker = taskTracker;
        this.resultConsolidator = resultConsolidator;
    }

    @RabbitListener(queues = "${app.rabbitmq.result-queue}")
    public void recibirResultado(TaskResultMessage resultado) {

        boolean registrado =
                taskTracker.registrarResultado(resultado);

        if (!registrado) {
            System.err.printf(
                    "Resultado NO registrado/duplicado: taskId=%s, comprobante=%s, %s%n",
                    resultado != null ? resultado.getTaskId() : "null",
                    resultado != null ? resultado.getIdComprobante() : "null",
                    taskTracker.resumenDiagnostico());
            resultConsolidator.consolidarSiCompleto();
            return;
        }

        int recibidos = taskTracker.getTotalResultados();
        int total = taskTracker.getTotalTareas();
        if (!resultado.isExitoso() || recibidos <= 5 || recibidos % 500 == 0 || (total > 0 && recibidos == total)) {
            System.out.println(
                    "Resultado recibido: "
                    + resultado.getTaskId()
                    + " | Comprobante: "
                    + resultado.getIdComprobante()
                    + " | Estado: "
                    + (resultado.isExitoso() ? "EXITOSA" : "FALLIDA"));
            mostrarProgreso();
        }

        resultConsolidator.consolidarSiCompleto();
    }

    private void mostrarProgreso() {

        int total = taskTracker.getTotalTareas();
        int recibidos = taskTracker.getTotalResultados();

        double porcentaje = total == 0
                ? 0
                : (recibidos * 100.0) / total;

        System.out.printf(
                "Progreso: %d/%d resultados (%.2f%%)%n",
                recibidos,
                total,
                porcentaje);
    }
}