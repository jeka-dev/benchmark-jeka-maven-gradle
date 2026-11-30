package com.baeldung.sample.invoice;

import java.time.Instant;
import java.util.List;
import java.math.BigDecimal;
import java.time.LocalDate;

public record InvoiceResponse(
        Long id,
        String number,
        String customerName,
        BigDecimal amount,
        BigDecimal taxRate,
        LocalDate issueDate,
        LocalDate dueDate,
        boolean paidOnline,
        String status,
        List<String> nextStatuses,
        Instant createdAt,
        Instant updatedAt) {
}
