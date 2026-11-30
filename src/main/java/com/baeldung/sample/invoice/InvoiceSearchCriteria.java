package com.baeldung.sample.invoice;

import com.baeldung.sample.common.Strings;

public record InvoiceSearchCriteria(String text, InvoiceStatus status) {

    public static InvoiceSearchCriteria of(String text, String status) {
        return new InvoiceSearchCriteria(Strings.trimToNull(text), Strings.isBlank(status) ? null : InvoiceStatus.parse(status));
    }

    public static InvoiceSearchCriteria all() {
        return new InvoiceSearchCriteria(null, null);
    }

    public boolean matches(Invoice entity) {
        if (status != null && entity.status() != status) {
            return false;
        }
        if (Strings.isBlank(text)) {
            return true;
        }
        return Strings.containsIgnoreCase(entity.number(), text) ||
                Strings.containsIgnoreCase(entity.customerName(), text);
    }

}
