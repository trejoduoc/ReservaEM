package com.sebatrejo.resem.backend.chat;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "mensajes")
public class MensajeEntity {
    @Id
    private String id;

    @Column(nullable = false)
    private String reservaId;

    @Column(nullable = false)
    private String senderId;

    @Column(nullable = false)
    private String senderName;

    @Column(nullable = false, length = 2000)
    private String body;

    @Column(nullable = false)
    private Instant timestamp;

    protected MensajeEntity() {
    }

    public MensajeEntity(String id, String reservaId, String senderId, String senderName, String body, Instant timestamp) {
        this.id = id;
        this.reservaId = reservaId;
        this.senderId = senderId;
        this.senderName = senderName;
        this.body = body;
        this.timestamp = timestamp;
    }

    public String getId() {
        return id;
    }

    public String getReservaId() {
        return reservaId;
    }

    public String getSenderId() {
        return senderId;
    }

    public String getSenderName() {
        return senderName;
    }

    public String getBody() {
        return body;
    }

    public Instant getTimestamp() {
        return timestamp;
    }
}