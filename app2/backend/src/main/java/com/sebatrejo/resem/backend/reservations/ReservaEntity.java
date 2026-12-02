package com.sebatrejo.resem.backend.reservations;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "reservas")
public class ReservaEntity {
    @Id
    private String id;

    @Column(nullable = false)
    private String usuarioId;

    @Column(nullable = false)
    private String usuarioNombre;

    @Column(nullable = false)
    private String usuarioCorreo;

    @Column(nullable = false)
    private String recintoId;

    @Column(nullable = false)
    private String recintoNombre;

    @Column(nullable = false)
    private String fecha;

    @Column(nullable = false)
    private String hora;

    @Column(nullable = false)
    private String estado;

    @Column(nullable = false)
    private Instant timestamp;

    protected ReservaEntity() {
    }

    public ReservaEntity(
            String id,
            String usuarioId,
            String usuarioNombre,
            String usuarioCorreo,
            String recintoId,
            String recintoNombre,
            String fecha,
            String hora,
            String estado,
            Instant timestamp
    ) {
        this.id = id;
        this.usuarioId = usuarioId;
        this.usuarioNombre = usuarioNombre;
        this.usuarioCorreo = usuarioCorreo;
        this.recintoId = recintoId;
        this.recintoNombre = recintoNombre;
        this.fecha = fecha;
        this.hora = hora;
        this.estado = estado;
        this.timestamp = timestamp;
    }

    public String getId() {
        return id;
    }

    public String getUsuarioId() {
        return usuarioId;
    }

    public String getUsuarioNombre() {
        return usuarioNombre;
    }

    public String getUsuarioCorreo() {
        return usuarioCorreo;
    }

    public String getRecintoId() {
        return recintoId;
    }

    public String getRecintoNombre() {
        return recintoNombre;
    }

    public String getFecha() {
        return fecha;
    }

    public String getHora() {
        return hora;
    }

    public String getEstado() {
        return estado;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }
}