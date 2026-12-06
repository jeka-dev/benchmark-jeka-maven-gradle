package com.baeldung.sample.invoice;

import java.math.BigDecimal;
import java.time.LocalDate;

public record InvoiceCreateRequest(
        String number,
        String customerName,
        BigDecimal amount,
        BigDecimal taxRate,
        LocalDate issueDate,
        LocalDate dueDate,
        Boolean paidOnline) {
}
