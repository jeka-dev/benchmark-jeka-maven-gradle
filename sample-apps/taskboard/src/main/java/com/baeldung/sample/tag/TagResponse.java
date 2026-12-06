package com.baeldung.sample.tag;

import java.time.Instant;
import java.util.List;


public record TagResponse(
        Long id,
        String label,
        String color,
        long usageCount,
        String status,
        List<String> nextStatuses,
        Instant createdAt,
        Instant updatedAt) {
}
