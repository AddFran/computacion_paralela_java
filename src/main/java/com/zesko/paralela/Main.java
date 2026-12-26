package com.zesko.paralela;

import com.zesko.paralela.model.Comprobante;
import com.zesko.paralela.model.Resultado;

import java.math.BigDecimal;
import java.time.LocalDate;

public class Main {

    public static void main(String[] args) {

        // Crear un comprobante
        Comprobante comprobante = new Comprobante(
            "COMP-001",
            "F001-00001",
            "Empresa ABC",
            "Cliente XYZ",
            LocalDate.now(),
            new BigDecimal("150.50")
        );

        // Mostrar información del comprobante
        System.out.println("=== COMPROBANTE ===");
        System.out.println("ID: " + comprobante.getId());
        System.out.println("Número: " + comprobante.getNumeroComprobante());
        System.out.println("Emisor: " + comprobante.getEmisor());
        System.out.println("Cliente: " + comprobante.getCliente());
        System.out.println("Fecha: " + comprobante.getFecha());
        System.out.println("Monto: " + comprobante.getMontoTotal());

        // Crear un resultado
        Resultado resultado = new Resultado(
            comprobante.getId(),
            true,
            "Comprobante procesado correctamente",
            comprobante.getMontoTotal()
        );

        // Mostrar información del resultado
        System.out.println("\n=== RESULTADO ===");
        System.out.println("ID: " + resultado.getIdComprobante());
        System.out.println("Exitoso: " + resultado.getExitoso());
        System.out.println("Mensaje: " + resultado.getMensaje());
        System.out.println("Monto: " + resultado.getMontoTotal());
    }
}