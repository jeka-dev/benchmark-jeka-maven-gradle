package com.baeldung.sample.project;

import java.time.Instant;
import java.util.List;
import java.math.BigDecimal;
import java.time.LocalDate;

public record ProjectResponse(
        Long id,
        String name,
        String description,
        BigDecimal budget,
        LocalDate startDate,
        LocalDate endDate,
        boolean confidential,
        String status,
        List<String> nextStatuses,
        Instant createdAt,
        Instant updatedAt) {
}
