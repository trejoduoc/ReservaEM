package com.sebatrejo.resem.backend.recintos;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "recintos")
public class RecintoEntity {
    @Id
    private String id;

    @Column(nullable = false)
    private String nombre;

    @Column(nullable = false)
    private String descripcion;

    @Column(nullable = false)
    private String estado;

    @Column(nullable = false)
    private int cuposTotales;

    @Column(name = "encargado_id")
    private String encargadoId;

    protected RecintoEntity() {
    }

    public RecintoEntity(String id, String nombre, String descripcion, String estado, int cuposTotales) {
        this.id = id;
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.estado = estado;
        this.cuposTotales = cuposTotales;
    }

    public String getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public String getEstado() {
        return estado;
    }

    public int getCuposTotales() {
        return cuposTotales;
    }

    public String getEncargadoId() {
        return encargadoId;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public void setEncargadoId(String encargadoId) {
        this.encargadoId = encargadoId;
    }
}