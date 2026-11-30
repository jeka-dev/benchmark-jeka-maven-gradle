package com.baeldung.sample.invoice;

import java.math.BigDecimal;
import java.util.Map;

public record InvoiceStatistics(
        long total,
        Map<String, Long> byStatus,
        BigDecimal amountTotal,
        BigDecimal taxRateTotal,
        long paidOnlineCount) {
}
