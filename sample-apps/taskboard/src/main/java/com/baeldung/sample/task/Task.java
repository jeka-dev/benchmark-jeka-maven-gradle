package com.baeldung.sample.task;

import java.time.Instant;
import java.time.LocalDate;

import com.baeldung.sample.common.Identifiable;

public record Task(
        Long id,
        String title,
        String description,
        int priority,
        int estimatedHours,
        LocalDate dueDate,
        boolean flagged,
        TaskStatus status,
        Instant createdAt,
        Instant updatedAt) implements Identifiable {

    public Task withId(Long newId) {
        return new Task(newId, title, description, priority, estimatedHours, dueDate, flagged, status, createdAt, updatedAt);
    }

    public Task withStatus(TaskStatus newStatus, Instant at) {
        return new Task(id, title, description, priority, estimatedHours, dueDate, flagged, newStatus, createdAt, at);
    }

}
