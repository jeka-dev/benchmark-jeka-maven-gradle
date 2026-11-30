package com.baeldung.sample.task;

import java.util.Map;

public record TaskStatistics(
        long total,
        Map<String, Long> byStatus,
        long priorityTotal,
        double priorityAverage,
        long estimatedHoursTotal,
        double estimatedHoursAverage,
        long flaggedCount) {
}
