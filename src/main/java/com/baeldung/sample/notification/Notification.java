package com.baeldung.sample.notification;

import java.time.Instant;


import com.baeldung.sample.common.Identifiable;

public record Notification(
        Long id,
        String recipient,
        String subject,
        String body,
        int retries,
        boolean urgent,
        NotificationStatus status,
        Instant createdAt,
        Instant updatedAt) implements Identifiable {

    public Notification withId(Long newId) {
        return new Notification(newId, recipient, subject, body, retries, urgent, status, createdAt, updatedAt);
    }

    public Notification withStatus(NotificationStatus newStatus, Instant at) {
        return new Notification(id, recipient, subject, body, retries, urgent, newStatus, createdAt, at);
    }

}
