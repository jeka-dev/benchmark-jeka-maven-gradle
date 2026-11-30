package com.baeldung.sample.invoice;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

final class InvoiceFixtures {

    static final Instant NOW = Instant.parse("2026-01-15T10:00:00Z");

    static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    private InvoiceFixtures() {
    }

    static InvoiceService newService() {
        return new InvoiceService(new InvoiceRepository(), new InvoiceValidator(), new InvoiceMapper(), CLOCK);
    }

    static InvoiceCreateRequest validCreateRequest(int i) {
        return new InvoiceCreateRequest("number " + i, "customerName " + i, new BigDecimal(i * 10 + ".50"), new BigDecimal(i * 10 + ".50"), LocalDate.of(2026, 3, 1).plusDays(i), LocalDate.of(2026, 3, 1).plusDays(i), i % 2 == 0);
    }

    static InvoiceCreateRequest requiredOnlyCreateRequest(int i) {
        return new InvoiceCreateRequest("number " + i, "customerName " + i, new BigDecimal(i * 10 + ".50"), null, LocalDate.of(2026, 3, 1).plusDays(i), null, null);
    }

    static InvoiceUpdateRequest fullUpdateRequest() {
        return new InvoiceUpdateRequest("updated number", "updated customerName", new BigDecimal("99.99"), new BigDecimal("99.99"), LocalDate.of(2027, 1, 1), LocalDate.of(2027, 1, 1), true);
    }

    static InvoiceUpdateRequest emptyUpdateRequest() {
        return new InvoiceUpdateRequest(null, null, null, null, null, null, null);
    }

}
