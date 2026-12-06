package com.baeldung.sample.comment;

import java.util.Map;

public record CommentStatistics(
        long total,
        Map<String, Long> byStatus,
        long likesTotal,
        double likesAverage,
        long editedCount) {
}
