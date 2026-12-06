package com.baeldung.sample.milestone;

import java.time.Instant;
import java.time.LocalDate;

import com.baeldung.sample.common.Identifiable;

public record Milestone(
        Long id,
        String title,
        String description,
        LocalDate targetDate,
        int progress,
        boolean critical,
        MilestoneStatus status,
        Instant createdAt,
        Instant updatedAt) implements Identifiable {

    public Milestone withId(Long newId) {
        return new Milestone(newId, title, description, targetDate, progress, critical, status, createdAt, updatedAt);
    }

    public Milestone withStatus(MilestoneStatus newStatus, Instant at) {
        return new Milestone(id, title, description, targetDate, progress, critical, newStatus, createdAt, at);
    }

}
