package com.zesko.paralela.master;

import com.zesko.paralela.messaging.TaskResultMessage;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicInteger;

@Component
public class TaskTracker {
    private volatile boolean loteCerrado = false;

    private final ConcurrentMap<String, String> estados =
            new ConcurrentHashMap<>();

    private final ConcurrentMap<String, TaskResultMessage> resultados =
            new ConcurrentHashMap<>();

    // Evita contabilizar dos veces la publicación de una tarea.
    private final Set<String> tareasPublicadas =
            ConcurrentHashMap.newKeySet();

    private final AtomicInteger exitosas = new AtomicInteger(0);
    private final AtomicInteger fallidas = new AtomicInteger(0);

    public void registrarTarea(String taskId) {
        estados.putIfAbsent(taskId, "PENDIENTE");
    }

    public void finalizarEnvioTareas() {
        loteCerrado = true;
    }

    public void marcarPublicada(String taskId) {
        if (!estados.containsKey(taskId)) {
            throw new IllegalArgumentException(
                    "La tarea no está registrada: " + taskId);
        }

        // El Set garantiza que cada publicación se cuente una sola vez.
        tareasPublicadas.add(taskId);

        // No sobrescribir un estado terminal si el Worker respondió rápido.
        estados.replace(taskId, "PENDIENTE", "PUBLICADA");
    }

    /**
     * Registra el resultado completo recibido desde un Worker.
     *
     * @return true si el resultado fue registrado por primera vez.
     */
    public boolean registrarResultado(TaskResultMessage resultado) {

        if (resultado == null || resultado.getTaskId() == null) {
            return false;
        }

        String taskId = resultado.getTaskId();

        if (!estados.containsKey(taskId)) {
            return false;
        }

        // Si RabbitMQ entrega nuevamente el mensaje, no duplicamos el resultado.
        TaskResultMessage anterior =
                resultados.putIfAbsent(taskId, resultado);

        if (anterior != null) {
            return false;
        }

        estados.compute(taskId, (id, estadoActual) -> {
            if (estadoActual == null) {
                return null;
            }

            return resultado.isExitoso() ? "EXITOSA" : "FALLIDA";
        });

        if (resultado.isExitoso()) {
            exitosas.incrementAndGet();
        } else {
            fallidas.incrementAndGet();
        }

        return true;
    }

    /*
     * Método de compatibilidad con el código anterior.
     * Para guardar el resultado completo se debe utilizar
     * registrarResultado(TaskResultMessage).
     */
    public boolean marcarCompletada(String taskId, boolean exitoso) {

        if (taskId == null || !estados.containsKey(taskId)) {
            return false;
        }

        String nuevoEstado = exitoso ? "EXITOSA" : "FALLIDA";

        final boolean[] actualizado = {false};

        estados.compute(taskId, (id, estadoActual) -> {

            if (estadoActual == null
                    || estadoActual.equals("EXITOSA")
                    || estadoActual.equals("FALLIDA")) {
                return estadoActual;
            }

            actualizado[0] = true;
            return nuevoEstado;
        });

        if (actualizado[0]) {
            if (exitoso) {
                exitosas.incrementAndGet();
            } else {
                fallidas.incrementAndGet();
            }
        }

        return actualizado[0];
    }

    public int getTotalTareas() {
        return estados.size();
    }

    public int getPublicadas() {
        return tareasPublicadas.size();
    }

    public int getExitosas() {
        return exitosas.get();
    }

    public int getFallidas() {
        return fallidas.get();
    }

    public int getPendientes() {
        return (int) estados.values().stream()
                .filter(estado ->
                        estado.equals("PENDIENTE")
                        || estado.equals("PUBLICADA"))
                .count();
    }

    public int getTotalResultados() {
        return resultados.size();
    }

    public boolean todasCompletadas() {
        return loteCerrado
                && getTotalTareas() > 0
                && getTotalResultados() == getTotalTareas();
    }

    public List<TaskResultMessage> getResultados() {

        List<TaskResultMessage> lista =
                new ArrayList<>(resultados.values());

        lista.sort(
                Comparator.comparing(
                        TaskResultMessage::getIdComprobante,
                        Comparator.nullsLast(String::compareTo)
                )
        );

        return lista;
    }
}