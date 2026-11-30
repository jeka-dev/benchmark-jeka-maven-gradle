package com.baeldung.sample.milestone;

import java.time.Instant;
import java.util.List;
import java.time.LocalDate;

public record MilestoneResponse(
        Long id,
        String title,
        String description,
        LocalDate targetDate,
        int progress,
        boolean critical,
        String status,
        List<String> nextStatuses,
        Instant createdAt,
        Instant updatedAt) {
}
