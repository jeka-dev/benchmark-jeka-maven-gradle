package com.baeldung.sample.notification;



public record NotificationCreateRequest(
        String recipient,
        String subject,
        String body,
        Integer retries,
        Boolean urgent) {
}
