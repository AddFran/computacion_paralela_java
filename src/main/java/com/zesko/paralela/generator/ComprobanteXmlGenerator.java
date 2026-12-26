package com.zesko.paralela.generator;

import java.io.IOException;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import java.util.Random;

import javax.xml.stream.XMLOutputFactory;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamWriter;

public class ComprobanteXmlGenerator {
    private static final int MIN_COMPROBANTES=10000;
    private static final int MAX_COMPROBANTES=50000;

    private static final Path DIRECTORIO_BASE=Path.of("data","comprobantes");

    private static final Random RANDOM=new Random();

    private static final String[] EMISORES={
        "Empresa ABC S.A.C.",
        "Comercial Sol & Luna S.A.C.",
        "Distribuidora del Sur S.R.L.",
        "Tecnologia Peruana S.A.C.",
        "Servicios Integrales E.I.R.L."
    };

    private static final String[] CLIENTES={
        "Juan Perez",
        "Maria Garcia",
        "Carlos Ramirez",
        "Ana Torres",
        "Luis Fernandez",
        "Empresa XYZ S.A.C.",
        "Comercial Andina S.R.L."
    };

    private static void validarCantidad(int cantidad){
        if(cantidad<MIN_COMPROBANTES || cantidad>MAX_COMPROBANTES){
            throw new IllegalArgumentException("La cantidad debe estar entre 10000 y 50000");
        }
    }

    private static Path generarComprobantes(int cantidad)
        throws IOException,XMLStreamException{
            Files.createDirectories(DIRECTORIO_BASE);
            Path directorioLote=Files.createTempDirectory(DIRECTORIO_BASE,"lote-");
            long inicio=System.currentTimeMillis();

            for(int i=1;i<=cantidad;i++){
                String id=String.format(Locale.ROOT,"CMP-%06d",i);
                String numeroComprobante=String.format(Locale.ROOT,"F0001-%08d",i);
                String emisor=EMISORES[RANDOM.nextInt(EMISORES.length)];
                String cliente=CLIENTES[RANDOM.nextInt(CLIENTES.length)];
                LocalDate fecha=generarFecha();
                BigDecimal montoTotal=generarMonto();
                Path archivo=directorioLote.resolve(
                    String.format(Locale.ROOT,"comprobante-%06d.xml",i)
                );
                escribirXml(archivo,id,numeroComprobante,emisor,cliente,fecha,montoTotal);

                if(i%1000==0){
                    System.out.println("Generados: "+i+"/"+cantidad);
                }
            }
            long fin=System.currentTimeMillis();
            System.out.println("Tiempo de generacion: "+(fin-inicio)+"ms");
            return directorioLote;
        }

    private static LocalDate generarFecha(){
        LocalDate fechaInicio=LocalDate.of(2024,1,1);
        LocalDate fechaFin=LocalDate.of(2027,1,1);
        long dias=ChronoUnit.DAYS.between(fechaInicio, fechaFin);
        int diasAleatorios=RANDOM.nextInt((int) dias);
        return fechaInicio.plusDays(diasAleatorios);
    }

    private static BigDecimal generarMonto(){
        long centimos=RANDOM.nextLong(1000L,5_000_000L);
        return BigDecimal.valueOf(centimos,2);
    }

    private static void escribirXml(
        Path archivo,String id,String numeroComprobante,String emisor,
        String cliente,LocalDate fecha,BigDecimal montoTotal
    )throws IOException,XMLStreamException{
        XMLOutputFactory factory=XMLOutputFactory.newFactory();
        try(OutputStream output=Files.newOutputStream(archivo)){
            XMLStreamWriter xml=factory.createXMLStreamWriter(output,"UTF-8");
            try{
                xml.writeStartDocument("UTF-8","1.0");
                xml.writeCharacters("\n");
                xml.writeStartElement("comprobante");
                escribirElemento(xml,"id",id);
                escribirElemento(xml,"numeroComprobante",numeroComprobante);
                escribirElemento(xml,"emisor",emisor);
                escribirElemento(xml,"cliente",cliente);
                escribirElemento(xml,"fecha",fecha.toString());
                escribirElemento(xml,"montoTotal",montoTotal.toPlainString());
                xml.writeEndElement();
                xml.writeEndDocument();

            }finally{
                xml.close();
            }
        }
    }

    private static void escribirElemento(XMLStreamWriter xml,String nombre,String valor)throws XMLStreamException{
        xml.writeCharacters("\n    ");
        xml.writeStartElement(nombre);
        xml.writeCharacters(valor);
        xml.writeEndElement();
    }

    public static void main(String[] args){
        try{
            int cantidad=args.length>0 ? Integer.parseInt(args[0]) : MIN_COMPROBANTES;
            validarCantidad(cantidad);

            Path directorioLote=generarComprobantes(cantidad);

            System.out.println("\n=================================");
            System.out.println("GENERACION FINALIZADA");
            System.out.println("=================================");
            System.out.println("Comprobantes generados: " + cantidad);
            System.out.println("Directorio: " + directorioLote.toAbsolutePath());
            System.out.println("=================================");
        }catch(NumberFormatException e){
            System.out.println("Error: Debes ingresar un numero entero");
        }catch(Exception e){
            System.out.println("Error durante la generacion: "+e.getMessage());
        }
    }

    
}
