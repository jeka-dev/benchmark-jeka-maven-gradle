package com.baeldung.sample.milestone;

import java.time.LocalDate;

public record MilestoneUpdateRequest(
        String title,
        String description,
        LocalDate targetDate,
        Integer progress,
        Boolean critical) {
}
