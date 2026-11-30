package com.baeldung.sample.project;

import java.time.Instant;
import java.math.BigDecimal;
import java.time.LocalDate;

import com.baeldung.sample.common.Identifiable;

public record Project(
        Long id,
        String name,
        String description,
        BigDecimal budget,
        LocalDate startDate,
        LocalDate endDate,
        boolean confidential,
        ProjectStatus status,
        Instant createdAt,
        Instant updatedAt) implements Identifiable {

    public Project withId(Long newId) {
        return new Project(newId, name, description, budget, startDate, endDate, confidential, status, createdAt, updatedAt);
    }

    public Project withStatus(ProjectStatus newStatus, Instant at) {
        return new Project(id, name, description, budget, startDate, endDate, confidential, newStatus, createdAt, at);
    }

}
