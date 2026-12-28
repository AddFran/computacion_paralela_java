package com.zesko.paralela.master;

import com.zesko.paralela.messaging.TaskResultMessage;
import com.zesko.paralela.sequential.SequentialProcessor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ResultConsistencyCheckerTest {

    @Test
    void debeValidarEquivalenciaEntreSecuencialYDistribuidoSinImportarOrden(@TempDir Path tempDir) throws Exception {
        Path seqCsv = tempDir.resolve("resultados_secuencial.csv");
        Path distCsv = tempDir.resolve("resultados_distribuidos.csv");

        Files.writeString(seqCsv, String.join("\n",
                "idComprobante,exitoso,mensaje,montoTotal",
                "\"CMP-000001\",true,\"Comprobante procesado correctamente\",16704.10",
                "\"CMP-000002\",true,\"Comprobante procesado correctamente\",37568.36",
                "\"CMP-000003\",false,\"El monto total debe ser mayor que cero\",0"
        ), StandardCharsets.UTF_8);

        // Orden distinto y representación decimal equivalente (16704.1 vs 16704.10)
        Files.writeString(distCsv, String.join("\n",
                "idComprobante,exitoso,mensaje,montoTotal",
                "\"CMP-000003\",false,\"El monto total debe ser mayor que cero\",0.00",
                "\"CMP-000001\",true,\"Comprobante procesado correctamente\",16704.10",
                "\"CMP-000002\",true,\"Comprobante procesado correctamente\",37568.36"
        ), StandardCharsets.UTF_8);

        ResultConsistencyChecker checker = new ResultConsistencyChecker();
        ResultConsistencyChecker.ComparisonReport report = checker.comparar(seqCsv, distCsv);

        assertTrue(report.equivalente(), "Los CSV deben ser equivalentes: " + report.diferencias());
        assertEquals(3, report.filasSecuencial());
        assertEquals(3, report.filasDistribuidas());
    }

    @Test
    void debeDetectarDiferenciasCuandoFaltaUnaFilaOElMontoDifiere(@TempDir Path tempDir) throws Exception {
        Path seqCsv = tempDir.resolve("resultados_secuencial.csv");
        Path distCsv = tempDir.resolve("resultados_distribuidos.csv");

        Files.writeString(seqCsv, String.join("\n",
                "idComprobante,exitoso,mensaje,montoTotal",
                "\"CMP-000001\",true,\"Comprobante procesado correctamente\",16704.10"
        ), StandardCharsets.UTF_8);

        Files.writeString(distCsv, String.join("\n",
                "idComprobante,exitoso,mensaje,montoTotal",
                "\"CMP-000001\",true,\"Comprobante procesado correctamente\",99999.99"
        ), StandardCharsets.UTF_8);

        ResultConsistencyChecker checker = new ResultConsistencyChecker();
        ResultConsistencyChecker.ComparisonReport report = checker.comparar(seqCsv, distCsv);

        assertFalse(report.equivalente());
        assertFalse(report.diferencias().isEmpty());
    }

    @Test
    void debeCoincidirProcesamientoSecuencialYConsolidacionDistribuidaSobreXmlReales(@TempDir Path tempDir) throws Exception {
        Path inputDir = tempDir.resolve("xml");
        Path outputDir = tempDir.resolve("out");
        Files.createDirectories(inputDir);
        Files.createDirectories(outputDir);

        List<String> xmls = List.of(
                "<?xml version=\"1.0\" encoding=\"UTF-8\"?><comprobante><id>CMP-000001</id><numeroComprobante>F0001-00000001</numeroComprobante><emisor>Empresa ABC</emisor><cliente>Cliente 1</cliente><fecha>2026-06-26</fecha><montoTotal>16704.10</montoTotal></comprobante>",
                "<?xml version=\"1.0\" encoding=\"UTF-8\"?><comprobante><id>CMP-000002</id><numeroComprobante>F0001-00000002</numeroComprobante><emisor>Empresa ABC</emisor><cliente>Cliente 2</cliente><fecha>2026-06-27</fecha><montoTotal>37568.36</montoTotal></comprobante>"
        );
        Files.writeString(inputDir.resolve("comprobante-000001.xml"), xmls.get(0), StandardCharsets.UTF_8);
        Files.writeString(inputDir.resolve("comprobante-000002.xml"), xmls.get(1), StandardCharsets.UTF_8);

        SequentialProcessor sequential = new SequentialProcessor(inputDir, outputDir);
        sequential.procesarTodos();

        TaskTracker tracker = new TaskTracker();
        ResultConsolidator consolidator = new ResultConsolidator(tracker);
        ReflectionTestUtils.setField(consolidator, "resultsDir", outputDir.toString());

        var processor = new com.zesko.paralela.processing.ComprobanteProcessor();
        var r2 = processor.procesar(inputDir.resolve("comprobante-000002.xml").toFile());
        var r1 = processor.procesar(inputDir.resolve("comprobante-000001.xml").toFile());

        tracker.registrarTarea("t1");
        tracker.registrarTarea("t2");
        tracker.registrarResultado(new TaskResultMessage("t2", r2.getIdComprobante(), r2.getExitoso(), r2.getMensaje(), r2.getMontoTotal()));
        tracker.registrarResultado(new TaskResultMessage("t1", r1.getIdComprobante(), r1.getExitoso(), r1.getMensaje(), r1.getMontoTotal()));
        tracker.finalizarEnvioTareas();
        consolidator.consolidarSiCompleto();

        ResultConsistencyChecker checker = new ResultConsistencyChecker();
        ResultConsistencyChecker.ComparisonReport report = checker.comparar(
                outputDir.resolve("resultados_secuencial.csv"),
                outputDir.resolve("resultados_distribuidos.csv")
        );

        assertTrue(report.equivalente(), "Secuencial y distribuido deben coincidir: " + report.diferencias());
    }
}
