package com.zesko.paralela.sequential;

import com.zesko.paralela.model.Resultado;
import com.zesko.paralela.processing.ComprobanteProcessor;

import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class SequentialProcessor{
    private final ComprobanteProcessor processor;
    private final Path inputDirectory;
    private final Path outputDirectory;

    public SequentialProcessor(){
        this(Paths.get("data","comprobantes/lote-16396749848212716628"), Paths.get("results"));
    }

    public SequentialProcessor(Path inputDirectory, Path outputDirectory){
        this.processor=new ComprobanteProcessor();
        this.inputDirectory=inputDirectory;
        this.outputDirectory=outputDirectory;
    }

    private List<Path> obtenerArchivosXML() throws IOException{
        if(!Files.exists(inputDirectory)){
            throw new IOException("No existe el directorio: "+inputDirectory);
        }
        try(var archivos=Files.list(inputDirectory)){
            return archivos.filter(
                Files::isRegularFile).filter(path->path.getFileName()
                .toString().toLowerCase().endsWith(".xml")
            ).sorted(Comparator.comparing(path->path.getFileName().toString())).toList();
        }
    }

    private void guardarResultados(List<Resultado> resultados) throws IOException{
        Files.createDirectories(outputDirectory);
        Path archivoSalida=outputDirectory.resolve("resultados_secuencial.csv");

        try(BufferedWriter writer=Files.newBufferedWriter(archivoSalida,StandardCharsets.UTF_8)){
            writer.write("idComprobante,exitoso,mensaje,montoTotal");
            writer.newLine();
            for(Resultado resultado : resultados){
                writer.write(escaparCSV(resultado.getIdComprobante())+ ","+ resultado.getExitoso()+ ","+ escaparCSV(resultado.getMensaje())+ ","+ resultado.getMontoTotal());
                writer.newLine();
            }
        }

        System.out.println("Resultados guardados en: "+archivoSalida);
    }

    private String escaparCSV(String valor){
        if(valor==null){return "";}
        return "\"" + valor.replace("\"", "\"\"") + "\"";
    }

    private void mostrarResumen(int total,int exitosos,int fallidos,double tiempoSegundos){
        System.out.println();
        System.out.println("======================================");
        System.out.println("           RESUMEN FINAL");
        System.out.println("======================================");

        System.out.println(
            "Total de comprobantes: " + total
        );

        System.out.println(
            "Procesados exitosamente: " + exitosos
        );

        System.out.println(
            "Procesados con errores: " + fallidos
        );

        System.out.printf(
            "Tiempo total: %.4f segundos%n",
            tiempoSegundos
        );

        // Cálculo del Throughput
        double throughput = tiempoSegundos > 0
                ? total / tiempoSegundos
                : 0;

        System.out.printf(
            "Throughput: %.2f comprobantes/segundo%n",
            throughput
        );
        System.out.println("======================================");
    }

    public void procesarTodos() throws IOException{
        List<Path> archivos = obtenerArchivosXML();
        if (archivos.isEmpty()) {
            System.out.println("No se encontraron comprobantes XML.");
            return;
        }

        List<Resultado> resultados=new ArrayList<>();

        int exitosos=0;
        int fallidos=0;

        System.out.println("======================================");
        System.out.println("       PROCESAMIENTO SECUENCIAL");
        System.out.println("======================================");

        System.out.println("Comprobantes encontrados: " + archivos.size());

        long inicio = System.nanoTime();

        for(Path archivo : archivos){
            try{
                File archivoXML=archivo.toFile();
                Resultado resultado=processor.procesar(archivoXML);
                resultados.add(resultado);
                if(resultado.getExitoso()){
                    exitosos++;
                }else{
                    fallidos++;
                }
            }catch(Exception e){
                fallidos++;
                System.err.println("Error procesando "+archivo.getFileName()+": "+e.getMessage());
            }
        }

        long fin=System.nanoTime();
        double tiempoSegundos=(fin-inicio)/1_000_000_000.0;

        guardarResultados(resultados);
        mostrarResumen(archivos.size(),exitosos,fallidos,tiempoSegundos);
    }

    public static void main(String[] args){
        Path inputDir = args.length > 0
                ? Paths.get(args[0])
                : Paths.get("data","comprobantes/lote-16396749848212716628");
        Path outputDir = args.length > 1
                ? Paths.get(args[1])
                : Paths.get("results");
        SequentialProcessor sequentialProcessor=new SequentialProcessor(inputDir, outputDir);
        try{
            sequentialProcessor.procesarTodos();
        }catch(IOException e){
            System.err.println("Error durante el procesamiento secuencial: "+e.getMessage());
            e.printStackTrace();
        }
    }

}
