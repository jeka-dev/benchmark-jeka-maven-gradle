package com.baeldung.sample.notification;

import java.util.Map;

public record NotificationStatistics(
        long total,
        Map<String, Long> byStatus,
        long retriesTotal,
        double retriesAverage,
        long urgentCount) {
}
