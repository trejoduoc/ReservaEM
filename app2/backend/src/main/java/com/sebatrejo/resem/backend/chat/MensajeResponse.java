package com.sebatrejo.resem.backend.chat;

import java.time.Instant;

public record MensajeResponse(String id, String senderId, String senderName, String body, Instant timestamp) {
    static MensajeResponse from(MensajeEntity mensaje) {
        return new MensajeResponse(
                mensaje.getId(), mensaje.getSenderId(), mensaje.getSenderName(), mensaje.getBody(), mensaje.getTimestamp()
        );
    }
}