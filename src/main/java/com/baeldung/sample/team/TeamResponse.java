package com.baeldung.sample.team;

import java.time.Instant;
import java.util.List;


public record TeamResponse(
        Long id,
        String name,
        String description,
        int maxMembers,
        boolean remote,
        String status,
        List<String> nextStatuses,
        Instant createdAt,
        Instant updatedAt) {
}
