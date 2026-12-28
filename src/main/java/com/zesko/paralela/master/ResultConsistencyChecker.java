package com.zesko.paralela.master;

import java.io.BufferedReader;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Utilidad de verificación del Módulo 8:
 * Compara resultados_secuencial.csv y resultados_distribuidos.csv
 * ordenando por idComprobante para certificar equivalencia exacta.
 */
public class ResultConsistencyChecker {

    public record CsvRow(
            String idComprobante,
            boolean exitoso,
            String mensaje,
            BigDecimal montoTotal
    ) {
        public boolean equivaleA(CsvRow otro) {
            if (otro == null) {
                return false;
            }
            boolean montoIgual = (this.montoTotal == null && otro.montoTotal == null)
                    || (this.montoTotal != null && otro.montoTotal != null
                    && this.montoTotal.compareTo(otro.montoTotal) == 0);

            return Objects.equals(this.idComprobante, otro.idComprobante)
                    && this.exitoso == otro.exitoso
                    && Objects.equals(this.mensaje, otro.mensaje)
                    && montoIgual;
        }
    }

    public record ComparisonReport(
            boolean equivalente,
            int filasSecuencial,
            int filasDistribuidas,
            List<String> diferencias
    ) {
    }

    public ComparisonReport comparar(Path csvSecuencial, Path csvDistribuido) throws IOException {
        List<CsvRow> secuencial = leerCsvOrdenado(csvSecuencial);
        List<CsvRow> distribuido = leerCsvOrdenado(csvDistribuido);

        List<String> diferencias = new ArrayList<>();

        if (secuencial.size() != distribuido.size()) {
            diferencias.add("Cantidad de filas distinta: secuencial="
                    + secuencial.size() + ", distribuido=" + distribuido.size());
        }

        int limite = Math.min(secuencial.size(), distribuido.size());
        for (int i = 0; i < limite; i++) {
            CsvRow rowSeq = secuencial.get(i);
            CsvRow rowDist = distribuido.get(i);
            if (!rowSeq.equivaleA(rowDist)) {
                diferencias.add("Diferencia en índice " + i
                        + " | secuencial=" + rowSeq
                        + " | distribuido=" + rowDist);
                if (diferencias.size() >= 20) {
                    diferencias.add("... (se omitieron diferencias adicionales)");
                    break;
                }
            }
        }

        return new ComparisonReport(
                diferencias.isEmpty(),
                secuencial.size(),
                distribuido.size(),
                diferencias
        );
    }

    public List<CsvRow> leerCsvOrdenado(Path archivo) throws IOException {
        if (!Files.exists(archivo)) {
            throw new IOException("No existe el archivo CSV: " + archivo.toAbsolutePath());
        }

        List<CsvRow> filas = new ArrayList<>();
        try (BufferedReader reader = Files.newBufferedReader(archivo, StandardCharsets.UTF_8)) {
            String header = reader.readLine();
            if (header == null) {
                return filas;
            }
            String linea;
            while ((linea = reader.readLine()) != null) {
                if (linea.isBlank()) {
                    continue;
                }
                List<String> campos = parseCsvLine(linea);
                if (campos.size() < 4) {
                    throw new IOException("Línea CSV inválida (<4 columnas): " + linea);
                }
                String id = campos.get(0);
                boolean exitoso = Boolean.parseBoolean(campos.get(1).trim());
                String mensaje = campos.get(2);
                String montoStr = campos.get(3).trim();
                BigDecimal monto = montoStr.isEmpty() ? null : new BigDecimal(montoStr);
                filas.add(new CsvRow(id, exitoso, mensaje, monto));
            }
        }

        filas.sort(Comparator.comparing(
                CsvRow::idComprobante,
                Comparator.nullsLast(String::compareTo)
        ));
        return filas;
    }

    static List<String> parseCsvLine(String linea) {
        List<String> campos = new ArrayList<>();
        StringBuilder actual = new StringBuilder();
        boolean enComillas = false;

        for (int i = 0; i < linea.length(); i++) {
            char c = linea.charAt(i);
            if (enComillas) {
                if (c == '"') {
                    if (i + 1 < linea.length() && linea.charAt(i + 1) == '"') {
                        actual.append('"');
                        i++;
                    } else {
                        enComillas = false;
                    }
                } else {
                    actual.append(c);
                }
            } else {
                if (c == '"') {
                    enComillas = true;
                } else if (c == ',') {
                    campos.add(actual.toString());
                    actual.setLength(0);
                } else {
                    actual.append(c);
                }
            }
        }
        campos.add(actual.toString());
        return campos;
    }

    public static void main(String[] args) throws IOException {
        Path seqPath = Paths.get(args.length > 0 ? args[0] : "results/resultados_secuencial.csv");
        Path distPath = Paths.get(args.length > 1 ? args[1] : "results/resultados_distribuidos.csv");

        ResultConsistencyChecker checker = new ResultConsistencyChecker();
        ComparisonReport report = checker.comparar(seqPath, distPath);

        System.out.println("==========================================");
        System.out.println("  VERIFICACIÓN DE CONSISTENCIA DE RESULTADOS");
        System.out.println("==========================================");
        System.out.println("Secuencial  (" + seqPath + "): " + report.filasSecuencial() + " filas");
        System.out.println("Distribuido (" + distPath + "): " + report.filasDistribuidas() + " filas");
        System.out.println("Equivalencia exacta: " + (report.equivalente() ? "SI (100% CONSISTENTE)" : "NO"));

        if (!report.equivalente()) {
            report.diferencias().forEach(System.err::println);
            System.exit(1);
        }
    }
}
