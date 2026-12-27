package com.zesko.paralela.processing;

import com.zesko.paralela.model.Resultado;
import java.io.File;

public class PruebaComprobanteProcessor {
    public static void main(String[] args){
        ComprobanteProcessor processor=new ComprobanteProcessor();
        File archivo=new File("data/comprobantes/lote-16396749848212716628/comprobante-000001.xml");
        Resultado resultado=processor.procesar(archivo);

        // Mostrar resultados
        System.out.println("===== RESULTADO =====");
        System.out.println("ID: "+resultado.getIdComprobante());
        System.out.println("Exitoso: "+resultado.getExitoso());
        System.out.println("Mensaje: "+resultado.getMensaje());
        System.out.println("Monto: "+resultado.getMontoTotal());

        procesarVarios();
    } 

    public static void procesarVarios(){
        ComprobanteProcessor processor=new ComprobanteProcessor();

        File carpeta=new File("data/comprobantes/lote-16396749848212716628");

        File[] archivos=carpeta.listFiles((dir, nombre) -> nombre.endsWith(".xml"));

        if(archivos==null){
            System.out.println("No se encontraron archivos.");
            return;
        }

        int exitosos=0;
        int fallidos=0;

        for(File archivo : archivos){
            Resultado resultado=processor.procesar(archivo);
            if(resultado.getExitoso()){
                exitosos++;
            }else{
                fallidos++;
            }
        }

        System.out.println("===== RESUMEN =====");
        System.out.println("Total: "+archivos.length);
        System.out.println("Exitosos: "+exitosos);
        System.out.println("Fallidos: "+fallidos);
    }
}
