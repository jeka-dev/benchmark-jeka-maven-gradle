package com.baeldung.sample.notification;


import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

final class NotificationFixtures {

    static final Instant NOW = Instant.parse("2026-01-15T10:00:00Z");

    static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    private NotificationFixtures() {
    }

    static NotificationService newService() {
        return new NotificationService(new NotificationRepository(), new NotificationValidator(), new NotificationMapper(), CLOCK);
    }

    static NotificationCreateRequest validCreateRequest(int i) {
        return new NotificationCreateRequest("user" + i + "@example.com", "subject " + i, "body " + i, 0 + (i % 11), i % 2 == 0);
    }

    static NotificationCreateRequest requiredOnlyCreateRequest(int i) {
        return new NotificationCreateRequest("user" + i + "@example.com", "subject " + i, null, null, null);
    }

    static NotificationUpdateRequest fullUpdateRequest() {
        return new NotificationUpdateRequest("updated@example.com", "updated subject", "updated body", 0, true);
    }

    static NotificationUpdateRequest emptyUpdateRequest() {
        return new NotificationUpdateRequest(null, null, null, null, null);
    }

}
