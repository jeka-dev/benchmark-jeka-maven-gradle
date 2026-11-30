package com.baeldung.sample.milestone;

import java.util.Map;

public record MilestoneStatistics(
        long total,
        Map<String, Long> byStatus,
        long progressTotal,
        double progressAverage,
        long criticalCount) {
}
