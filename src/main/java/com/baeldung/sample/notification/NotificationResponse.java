package com.baeldung.sample.notification;

import java.time.Instant;
import java.util.List;


public record NotificationResponse(
        Long id,
        String recipient,
        String subject,
        String body,
        int retries,
        boolean urgent,
        String status,
        List<String> nextStatuses,
        Instant createdAt,
        Instant updatedAt) {
}
