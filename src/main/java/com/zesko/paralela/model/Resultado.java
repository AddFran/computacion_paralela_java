package com.zesko.paralela.model;

import java.math.BigDecimal;

public class Resultado {
    private String idComprobante;
    private boolean exitoso;
    private String mensaje;
    private BigDecimal montoTotal;

    public Resultado(){}
    public Resultado(String idComprobante,boolean exitoso,String mensaje,BigDecimal montoTotal){
        this.idComprobante=idComprobante;
        this.exitoso=exitoso;
        this.mensaje=mensaje;
        this.montoTotal=montoTotal;
    }

    public String getIdComprobante(){return this.idComprobante;}
    public void setIdComprobante(String idComprobante){this.idComprobante=idComprobante;}

    public boolean getExitoso(){return this.exitoso;}
    public void setExitoso(boolean exitoso){this.exitoso=exitoso;}

    public String getMensaje(){return this.mensaje;}
    public void setMensaje(String mensaje){this.mensaje=mensaje;}

    public BigDecimal getMontoTotal(){return this.montoTotal;}
    public void setMontoTotal(BigDecimal montoTotal){this.montoTotal=montoTotal;}
}
