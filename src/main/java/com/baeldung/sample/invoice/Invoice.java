package com.baeldung.sample.invoice;

import java.time.Instant;
import java.math.BigDecimal;
import java.time.LocalDate;

import com.baeldung.sample.common.Identifiable;

public record Invoice(
        Long id,
        String number,
        String customerName,
        BigDecimal amount,
        BigDecimal taxRate,
        LocalDate issueDate,
        LocalDate dueDate,
        boolean paidOnline,
        InvoiceStatus status,
        Instant createdAt,
        Instant updatedAt) implements Identifiable {

    public Invoice withId(Long newId) {
        return new Invoice(newId, number, customerName, amount, taxRate, issueDate, dueDate, paidOnline, status, createdAt, updatedAt);
    }

    public Invoice withStatus(InvoiceStatus newStatus, Instant at) {
        return new Invoice(id, number, customerName, amount, taxRate, issueDate, dueDate, paidOnline, newStatus, createdAt, at);
    }

}
