package com.baeldung.sample.attachment;

import java.util.Map;

public record AttachmentStatistics(
        long total,
        Map<String, Long> byStatus,
        long sizeBytesTotal,
        double sizeBytesAverage,
        long publicLinkCount) {
}
