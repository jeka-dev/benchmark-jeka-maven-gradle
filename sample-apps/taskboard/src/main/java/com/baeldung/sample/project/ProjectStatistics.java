package com.baeldung.sample.project;

import java.math.BigDecimal;
import java.util.Map;

public record ProjectStatistics(
        long total,
        Map<String, Long> byStatus,
        BigDecimal budgetTotal,
        long confidentialCount) {
}
