package com.baeldung.sample.notification;

import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import com.baeldung.sample.common.Strings;
import com.baeldung.sample.common.ValidationException;

/**
 * Lifecycle of a {@link Notification}, with the allowed transitions between statuses.
 */
public enum NotificationStatus {

    PENDING,
    SENT,
    FAILED,
    READ;

    private static final Map<NotificationStatus, Set<NotificationStatus>> TRANSITIONS = new EnumMap<>(NotificationStatus.class);

    static {
        TRANSITIONS.put(PENDING, EnumSet.of(SENT, FAILED));
        TRANSITIONS.put(SENT, EnumSet.of(READ));
        TRANSITIONS.put(FAILED, EnumSet.of(PENDING));
        TRANSITIONS.put(READ, EnumSet.noneOf(NotificationStatus.class));
    }

    public static NotificationStatus initial() {
        return PENDING;
    }

    public static NotificationStatus parse(String value) {
        if (Strings.isBlank(value)) {
            throw new ValidationException("status", "must not be blank");
        }
        try {
            return valueOf(value.trim().toUpperCase(Locale.ROOT).replace('-', '_'));
        } catch (IllegalArgumentException e) {
            throw new ValidationException("status", "unknown status '" + value + "'");
        }
    }

    public boolean canTransitionTo(NotificationStatus target) {
        return TRANSITIONS.get(this).contains(target);
    }

    public Set<NotificationStatus> nextStatuses() {
        return Collections.unmodifiableSet(TRANSITIONS.get(this));
    }

    public boolean isTerminal() {
        return TRANSITIONS.get(this).isEmpty();
    }

}
