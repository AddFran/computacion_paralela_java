package com.zesko.paralela.processing;

import com.zesko.paralela.model.Comprobante;
import com.zesko.paralela.model.Resultado;

import java.io.File;
import java.math.BigDecimal;
import java.time.LocalDate;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

public class ComprobanteProcessor {
    private Document leerXml(File archivo) throws Exception{
        DocumentBuilderFactory factory=DocumentBuilderFactory.newInstance();

        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl",true);
        factory.setFeature("http://xml.org/sax/features/external-general-entities",false);
        factory.setFeature("http://xml.org/sax/features/external-parameter-entities",false);

        factory.setXIncludeAware(false);
        factory.setExpandEntityReferences(false);

        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA,"");

        DocumentBuilder builder=factory.newDocumentBuilder();
        Document documento=builder.parse(archivo);
        documento.getDocumentElement().normalize();
        return documento;
    }

    private String obtenerValor(Element elemento,String etiqueta){
        NodeList nodos=elemento.getElementsByTagName(etiqueta);
        if(nodos.getLength()==0){
            return null;
        }

        String valor=nodos.item(0).getTextContent();

        if(valor==null || valor.trim().isEmpty()){
            return null;
        }

        return valor.trim();
    }

    private Comprobante convertirComprobante(Document documento){
        Element raiz=documento.getDocumentElement();
        String id=obtenerValor(raiz,"id");
        String numeroComprobante=obtenerValor(raiz,"numeroComprobante");
        String emisor=obtenerValor(raiz,"emisor");
        String cliente=obtenerValor(raiz,"cliente");
        String fechaTexto=obtenerValor(raiz,"fecha");
        String montoTexto=obtenerValor(raiz,"montoTotal");

        LocalDate fecha=LocalDate.parse(fechaTexto);
        BigDecimal montoTotal=new BigDecimal(montoTexto);

        Comprobante comprobante=new Comprobante(id,numeroComprobante,emisor,cliente,fecha,montoTotal);

        return comprobante;
    }

    private void validaeComprobante(Comprobante comprobante){
        if(comprobante.getId()==null || comprobante.getId().isBlank()){
            throw new IllegalArgumentException("El ID del comprobante es obligatorio");
        }
        if(comprobante.getNumeroComprobante()==null || comprobante.getNumeroComprobante().isBlank()){
            throw new IllegalArgumentException("El numero de comprobante es obligatorio");
        }
        if(comprobante.getEmisor()==null || comprobante.getEmisor().isBlank()){
            throw new IllegalArgumentException("El nombre del emisor es obligatorio");
        }
        if(comprobante.getCliente()==null || comprobante.getCliente().isBlank()){
            throw new IllegalArgumentException("El nombre del cliente es obligatorio");
        }
        if(comprobante.getFecha()==null){
            throw new IllegalArgumentException("La fecha es obligatoria");
        }
        if(comprobante.getMontoTotal()==null){
            throw new IllegalArgumentException("El monto total es obligatorio");
        }
        if(comprobante.getMontoTotal().compareTo(BigDecimal.ZERO)<=0) {
            throw new IllegalArgumentException("El monto total debe ser mayor que cero");
        }
    }

    public Resultado procesar(File archivo){
        try{
            Document documento=leerXml(archivo);
            Comprobante comprobante=convertirComprobante(documento);
            validaeComprobante(comprobante);
            Resultado resultado=new Resultado();

            resultado.setIdComprobante(comprobante.getId());
            resultado.setExitoso(true);
            resultado.setMensaje("Comprobante procesado correctamente");
            resultado.setMontoTotal(comprobante.getMontoTotal());

            return resultado;
        }catch(Exception e){
            Resultado resultado=new Resultado();
            resultado.setIdComprobante(archivo.getName());
            resultado.setExitoso(false);
            resultado.setMensaje(e.getMessage());
            resultado.setMontoTotal(BigDecimal.ZERO);

            return resultado;
        }
    }
}
