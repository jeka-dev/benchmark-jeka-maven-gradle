package com.baeldung.sample.tag;

import java.util.Map;

public record TagStatistics(
        long total,
        Map<String, Long> byStatus,
        long usageCountTotal,
        double usageCountAverage) {
}
