package com.baeldung.sample.member;

import java.util.Map;

public record MemberStatistics(
        long total,
        Map<String, Long> byStatus,
        long seniorityTotal,
        double seniorityAverage,
        long adminCount) {
}
