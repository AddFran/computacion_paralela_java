package com.zesko.paralela.master;

import com.zesko.paralela.messaging.MessageProducer;
import com.zesko.paralela.messaging.TaskMessage;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
public class MasterService {
    private final MessageProducer messageProducer;
    private final TaskTracker taskTracker;
    private final ResultConsolidator resultConsolidator;

    @Value("${app.data.dir:data/comprobantes/lote-16396749848212716628}")
    private String dataDir;

    public MasterService(MessageProducer messageProducer, TaskTracker taskTracker) {
        this(messageProducer, taskTracker, null);
    }

    @Autowired
    public MasterService(
            MessageProducer messageProducer,
            TaskTracker taskTracker,
            ResultConsolidator resultConsolidator) {
        this.messageProducer = messageProducer;
        this.taskTracker = taskTracker;
        this.resultConsolidator = resultConsolidator;
    }

    public void iniciarProcesamiento() throws IOException {
        long inicio = System.currentTimeMillis();
        Path directorio = resolverDirectorioLote(Paths.get(dataDir));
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
            System.out.println("No se encontraron comprobantes XML en: " + directorio);
            return;
        }

        taskTracker.iniciarLote();

        System.out.println("\n==================================");
        System.out.println("       INICIANDO MASTER");
        System.out.println("==================================");
        System.out.println("Directorio de entrada: " + directorio.toAbsolutePath());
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
                    .toString()
                    .replace('\\', '/');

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
                    System.out.println("Tareas enviadas: " + enviados + "/" + archivos.size());
                }

            } catch (Exception e) {
                System.err.println("Error enviando tarea " + taskId + ": " + e.getMessage());
            }

        }
        taskTracker.finalizarEnvioTareas();

        // Evita condición de carrera si los Workers completaron todas las tareas
        // antes de que finalizarEnvioTareas() fuera invocado.
        if (resultConsolidator != null) {
            resultConsolidator.consolidarSiCompleto();
        }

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

    private Path resolverDirectorioLote(Path base) throws IOException {
        if (!Files.exists(base)) {
            throw new IOException("No existe el directorio: " + base);
        }
        try (var stream = Files.list(base)) {
            boolean contieneXml = stream.anyMatch(p ->
                    Files.isRegularFile(p) && p.getFileName().toString().toLowerCase().endsWith(".xml"));
            if (contieneXml) {
                return base;
            }
        }
        try (var subdirs = Files.list(base)) {
            return subdirs
                    .filter(Files::isDirectory)
                    .sorted(Comparator.comparing(p -> p.getFileName().toString()))
                    .findFirst()
                    .orElseThrow(() -> new IOException("No se encontraron subdirectorios de lote XML en: " + base));
        }
    }

}
