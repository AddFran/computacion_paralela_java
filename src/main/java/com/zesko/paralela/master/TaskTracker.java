package com.zesko.paralela.master;

import com.zesko.paralela.messaging.TaskResultMessage;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

@Component
public class TaskTracker {
    private volatile boolean loteCerrado = false;
    private final AtomicLong inicioLoteNanos = new AtomicLong(0L);
    private final AtomicLong finLoteNanos = new AtomicLong(0L);

    private final ConcurrentMap<String, String> estados =
            new ConcurrentHashMap<>();

    private final ConcurrentMap<String, TaskResultMessage> resultados =
            new ConcurrentHashMap<>();

    // Evita contabilizar dos veces la publicación de una tarea.
    private final Set<String> tareasPublicadas =
            ConcurrentHashMap.newKeySet();

    // Evita duplicación de resultados por idComprobante ante reenvíos/reentregas.
    private final Set<String> comprobantesProcesados =
            ConcurrentHashMap.newKeySet();

    private final AtomicInteger exitosas = new AtomicInteger(0);
    private final AtomicInteger fallidas = new AtomicInteger(0);
    private final AtomicInteger duplicadosIgnorados = new AtomicInteger(0);

    public void iniciarLote() {
        inicioLoteNanos.compareAndSet(0L, System.nanoTime());
    }

    public void registrarTarea(String taskId) {
        iniciarLote();
        estados.putIfAbsent(taskId, "PENDIENTE");
    }

    public void finalizarEnvioTareas() {
        loteCerrado = true;
    }

    public void registrarFinConsolidacion() {
        finLoteNanos.compareAndSet(0L, System.nanoTime());
    }

    public double getTiempoTotalSegundos() {
        long inicio = inicioLoteNanos.get();
        if (inicio == 0L) {
            return 0.0;
        }
        long fin = finLoteNanos.get() != 0L ? finLoteNanos.get() : System.nanoTime();
        return (fin - inicio) / 1_000_000_000.0;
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
     * Registra el resultado completo recibido desde un Worker de manera atómica e idempotente.
     * Garantiza exclusión mutua por taskId y unicidad por idComprobante ante reentregas de RabbitMQ.
     *
     * @return true si el resultado fue registrado por primera vez.
     */
    public boolean registrarResultado(TaskResultMessage resultado) {

        if (resultado == null || resultado.getTaskId() == null) {
            return false;
        }

        String taskId = resultado.getTaskId();
        final boolean[] registrado = {false};

        estados.computeIfPresent(taskId, (id, estadoActual) -> {
            if ("EXITOSA".equals(estadoActual) || "FALLIDA".equals(estadoActual)) {
                duplicadosIgnorados.incrementAndGet();
                return estadoActual;
            }

            String idComprobante = resultado.getIdComprobante();
            if (idComprobante != null && !comprobantesProcesados.add(idComprobante)) {
                duplicadosIgnorados.incrementAndGet();
                return estadoActual;
            }

            TaskResultMessage anterior = resultados.putIfAbsent(taskId, resultado);
            if (anterior != null) {
                duplicadosIgnorados.incrementAndGet();
                return estadoActual;
            }

            if (resultado.isExitoso()) {
                exitosas.incrementAndGet();
            } else {
                fallidas.incrementAndGet();
            }

            registrado[0] = true;
            return resultado.isExitoso() ? "EXITOSA" : "FALLIDA";
        });

        return registrado[0];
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

    public int getDuplicadosIgnorados() {
        return duplicadosIgnorados.get();
    }

    public boolean isLoteCerrado() {
        return loteCerrado;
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

    public List<String> getTaskIdsPendientes(int limite) {
        return estados.entrySet().stream()
                .filter(e -> "PENDIENTE".equals(e.getValue()) || "PUBLICADA".equals(e.getValue()))
                .limit(limite)
                .map(Map.Entry::getKey)
                .toList();
    }

    public String resumenDiagnostico() {
        return String.format(
                "loteCerrado=%s, totalTareas=%d, publicadas=%d, resultados=%d, exitosas=%d, fallidas=%d, pendientes=%d, duplicados=%d",
                loteCerrado,
                getTotalTareas(),
                getPublicadas(),
                getTotalResultados(),
                exitosas.get(),
                fallidas.get(),
                getPendientes(),
                duplicadosIgnorados.get()
        );
    }
}