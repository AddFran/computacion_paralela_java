package com.zesko.paralela.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public class Comprobante {
    private String id;
    private String numeroComprobante;
    private String emisor;
    private String cliente;
    private LocalDate fecha;
    private BigDecimal montoTotal;

    public Comprobante() {}
    public Comprobante(String id,String numeroComprobante, String emisor,String cliente,LocalDate fecha,BigDecimal montoTotal){
        this.id=id;
        this.numeroComprobante=numeroComprobante;
        this.emisor=emisor;
        this.cliente=cliente;
        this.fecha=fecha;
        this.montoTotal=montoTotal;
    }

    public String getId(){return this.id;}
    public void setId(String id){this.id=id;}

    public String getNumeroComprobante(){return this.numeroComprobante;}
    public void setNumeroComprobante(String numeroComprobante){this.numeroComprobante=numeroComprobante;}

    public String getEmisor(){return this.emisor;}
    public void setEmisor(String emisor){this.emisor=emisor;}

    public String getCliente(){return this.cliente;}
    public void setCliente(String cliente){this.cliente=cliente;}

    public LocalDate getFecha(){return this.fecha;}
    public void setFecha(LocalDate fecha){this.fecha=fecha;}

    public BigDecimal getMontoTotal(){return this.montoTotal;}
    public void setMontoTotal(BigDecimal montoTotal){this.montoTotal=montoTotal;}
}
