package com.baeldung.sample.invoice;

import java.math.BigDecimal;
import java.time.LocalDate;

public record InvoiceUpdateRequest(
        String number,
        String customerName,
        BigDecimal amount,
        BigDecimal taxRate,
        LocalDate issueDate,
        LocalDate dueDate,
        Boolean paidOnline) {
}
