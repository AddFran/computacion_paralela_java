package com.zesko.paralela.messaging;

public class TaskMessage {

    private String taskId;
    private String comprobanteId;
    private String rutaArchivo;

    // Constructor vacío
    public TaskMessage(){}

    // Constructor completo
    public TaskMessage(String taskId,String contenido,String fechaCreacion){
        this.taskId=taskId;
        this.comprobanteId=contenido;
        this.rutaArchivo=fechaCreacion;
    }

    // Getters y Setters
    public String getTaskId(){return taskId;}
    public void setTaskId(String taskId){this.taskId = taskId;}

    public String getComprobanteId(){return comprobanteId;}
    public void setComprobanteId(String contenido){this.comprobanteId=contenido;}

    public String getRutaArchivo(){return rutaArchivo;}
    public void setRutaArchivo(String fechaCreacion){this.rutaArchivo=fechaCreacion;}
}