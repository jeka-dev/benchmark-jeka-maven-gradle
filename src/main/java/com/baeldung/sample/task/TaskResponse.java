package com.baeldung.sample.task;

import java.time.Instant;
import java.util.List;
import java.time.LocalDate;

public record TaskResponse(
        Long id,
        String title,
        String description,
        int priority,
        int estimatedHours,
        LocalDate dueDate,
        boolean flagged,
        String status,
        List<String> nextStatuses,
        Instant createdAt,
        Instant updatedAt) {
}
