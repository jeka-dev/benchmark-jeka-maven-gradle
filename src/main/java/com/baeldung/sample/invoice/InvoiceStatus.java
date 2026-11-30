package com.baeldung.sample.invoice;

import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import com.baeldung.sample.common.Strings;
import com.baeldung.sample.common.ValidationException;

/**
 * Lifecycle of a {@link Invoice}, with the allowed transitions between statuses.
 */
public enum InvoiceStatus {

    DRAFT,
    ISSUED,
    OVERDUE,
    PAID,
    VOID;

    private static final Map<InvoiceStatus, Set<InvoiceStatus>> TRANSITIONS = new EnumMap<>(InvoiceStatus.class);

    static {
        TRANSITIONS.put(DRAFT, EnumSet.of(ISSUED, VOID));
        TRANSITIONS.put(ISSUED, EnumSet.of(OVERDUE, PAID, VOID));
        TRANSITIONS.put(OVERDUE, EnumSet.of(PAID, VOID));
        TRANSITIONS.put(PAID, EnumSet.noneOf(InvoiceStatus.class));
        TRANSITIONS.put(VOID, EnumSet.noneOf(InvoiceStatus.class));
    }

    public static InvoiceStatus initial() {
        return DRAFT;
    }

    public static InvoiceStatus parse(String value) {
        if (Strings.isBlank(value)) {
            throw new ValidationException("status", "must not be blank");
        }
        try {
            return valueOf(value.trim().toUpperCase(Locale.ROOT).replace('-', '_'));
        } catch (IllegalArgumentException e) {
            throw new ValidationException("status", "unknown status '" + value + "'");
        }
    }

    public boolean canTransitionTo(InvoiceStatus target) {
        return TRANSITIONS.get(this).contains(target);
    }

    public Set<InvoiceStatus> nextStatuses() {
        return Collections.unmodifiableSet(TRANSITIONS.get(this));
    }

    public boolean isTerminal() {
        return TRANSITIONS.get(this).isEmpty();
    }

}
