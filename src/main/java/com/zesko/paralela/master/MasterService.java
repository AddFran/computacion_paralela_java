package com.zesko.paralela.master;

import com.zesko.paralela.messaging.MessageProducer;
import com.zesko.paralela.messaging.TaskMessage;

import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.UUID;

@Service
public class MasterService {
    private final MessageProducer messageProducer;
    private final TaskTracker taskTracker;

    public MasterService(MessageProducer messageProducer,TaskTracker taskTracker) {
        this.messageProducer = messageProducer;
        this.taskTracker = taskTracker;
    }

    public void iniciarProcesamiento() throws IOException {
        long inicio = System.currentTimeMillis();
        Path directorio = Paths.get("data/comprobantes/lote-16396749848212716628"); //data/comprobantes/lote-16396749848212716628
        if (!Files.exists(directorio)) {
            throw new IOException(
                    "No existe el directorio: " + directorio
            );
        }
        List<Path> archivos;
        try (var stream = Files.list(directorio)) {
            archivos = stream
                    .filter(Files::isRegularFile)
                    .filter(archivo ->
                            archivo.toString()
                                    .toLowerCase()
                                    .endsWith(".xml"))
                    .sorted()
                    .toList();
        }
        if (archivos.isEmpty()) {
            System.out.println( "No se encontraron comprobantes XML.");
            return;
        }

        System.out.println("\n==================================");
        System.out.println("       INICIANDO MASTER");
        System.out.println("==================================");

        System.out.println(
                "Comprobantes encontrados: " + archivos.size()
        );

        int enviados = 0;

        for (Path archivo : archivos) {
            String taskId = UUID.randomUUID().toString();
            String nombreArchivo = archivo.getFileName().toString();
            String comprobanteId = nombreArchivo
                    .replace(".xml", "");

            String rutaArchivo = directorio
                    .resolve(nombreArchivo)
                    .toString();

            TaskMessage mensaje = new TaskMessage(
                    taskId,
                    comprobanteId,
                    rutaArchivo
            );

            taskTracker.registrarTarea(taskId);

            try {
                messageProducer.enviarMensaje(mensaje);
                taskTracker.marcarPublicada(taskId);
                enviados++;

                if (enviados % 1000 == 0) {
                    System.out.println("Tareas enviadas: " + enviados +"/" + archivos.size());
                }

            } catch (Exception e) {
                System.err.println("Error enviando tarea " + taskId +": " + e.getMessage());
            }

        }
        taskTracker.finalizarEnvioTareas();

        long fin = System.currentTimeMillis();
        double tiempo = (fin - inicio) / 1000.0;

        System.out.println("\n==================================");
        System.out.println("       ENVÍO FINALIZADO");
        System.out.println("==================================");
        System.out.println("Total de comprobantes: " + archivos.size());
        System.out.println("Tareas publicadas: " + taskTracker.getPublicadas());
        System.out.println("Tareas pendientes: " + taskTracker.getPendientes());
        System.out.println("Tiempo de publicación: " + tiempo + " segundos");
    }

}
