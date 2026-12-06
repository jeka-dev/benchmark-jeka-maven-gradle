package com.baeldung.sample.project;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ProjectUpdateRequest(
        String name,
        String description,
        BigDecimal budget,
        LocalDate startDate,
        LocalDate endDate,
        Boolean confidential) {
}
