package com.baeldung.sample.task;

import java.time.LocalDate;

public record TaskUpdateRequest(
        String title,
        String description,
        Integer priority,
        Integer estimatedHours,
        LocalDate dueDate,
        Boolean flagged) {
}
