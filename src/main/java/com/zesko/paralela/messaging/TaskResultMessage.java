package com.zesko.paralela.messaging;

import java.math.BigDecimal;

public class TaskResultMessage {

    private String taskId;
    private String idComprobante;
    private boolean exitoso;
    private String mensaje;
    private BigDecimal montoTotal;

    public TaskResultMessage() {
    }

    public TaskResultMessage(
            String taskId,
            String comprobanteId,
            boolean exitoso,
            String mensaje,
            BigDecimal montoTotal) {

        this.taskId = taskId;
        this.idComprobante = comprobanteId;
        this.exitoso = exitoso;
        this.mensaje = mensaje;
        this.montoTotal = montoTotal;
    }

    public String getTaskId() {
        return taskId;
    }

    public void setTaskId(String taskId) {
        this.taskId = taskId;
    }

    public String getIdComprobante() {
        return idComprobante;
    }

    public void setIdComprobante(String comprobanteId) {
        this.idComprobante = comprobanteId;
    }

    public boolean isExitoso() {
        return exitoso;
    }

    public void setExitoso(boolean exitoso) {
        this.exitoso = exitoso;
    }

    public String getMensaje() {
        return mensaje;
    }

    public void setMensaje(String mensaje) {
        this.mensaje = mensaje;
    }

    public BigDecimal getMontoTotal() {
        return montoTotal;
    }

    public void setMontoTotal(BigDecimal montoTotal) {
        this.montoTotal = montoTotal;
    }
}
