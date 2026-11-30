package com.baeldung.sample.task;

import java.time.LocalDate;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

final class TaskFixtures {

    static final Instant NOW = Instant.parse("2026-01-15T10:00:00Z");

    static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    private TaskFixtures() {
    }

    static TaskService newService() {
        return new TaskService(new TaskRepository(), new TaskValidator(), new TaskMapper(), CLOCK);
    }

    static TaskCreateRequest validCreateRequest(int i) {
        return new TaskCreateRequest("title " + i, "description " + i, 1 + (i % 5), 0 + (i % 501), LocalDate.of(2026, 3, 1).plusDays(i), i % 2 == 0);
    }

    static TaskCreateRequest requiredOnlyCreateRequest(int i) {
        return new TaskCreateRequest("title " + i, null, 1 + (i % 5), null, null, null);
    }

    static TaskUpdateRequest fullUpdateRequest() {
        return new TaskUpdateRequest("updated title", "updated description", 1, 0, LocalDate.of(2027, 1, 1), true);
    }

    static TaskUpdateRequest emptyUpdateRequest() {
        return new TaskUpdateRequest(null, null, null, null, null, null);
    }

}
