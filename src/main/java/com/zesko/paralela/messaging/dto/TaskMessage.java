package com.zesko.paralela.messaging.dto;

public class TaskMessage {

    private String taskId;
    private String contenido;
    private String fechaCreacion;

    // Constructor vacío
    public TaskMessage(){}

    // Constructor completo
    public TaskMessage(String taskId,String contenido,String fechaCreacion){
        this.taskId=taskId;
        this.contenido=contenido;
        this.fechaCreacion=fechaCreacion;
    }

    // Getters y Setters
    public String getTaskId(){return taskId;}
    public void setTaskId(String taskId){this.taskId = taskId;}

    public String getContenido(){return contenido;}
    public void setContenido(String contenido){this.contenido=contenido;}

    public String getFechaCreacion(){return fechaCreacion;}
    public void setFechaCreacion(String fechaCreacion){this.fechaCreacion=fechaCreacion;}
}