package com.baeldung.sample.team;

import java.util.Map;

public record TeamStatistics(
        long total,
        Map<String, Long> byStatus,
        long maxMembersTotal,
        double maxMembersAverage,
        long remoteCount) {
}
