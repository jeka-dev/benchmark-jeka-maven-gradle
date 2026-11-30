package com.baeldung.sample.notification;



public record NotificationUpdateRequest(
        String recipient,
        String subject,
        String body,
        Integer retries,
        Boolean urgent) {
}
