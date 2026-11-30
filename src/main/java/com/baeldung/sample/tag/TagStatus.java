package com.baeldung.sample.tag;

import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import com.baeldung.sample.common.Strings;
import com.baeldung.sample.common.ValidationException;

/**
 * Lifecycle of a {@link Tag}, with the allowed transitions between statuses.
 */
public enum TagStatus {

    ACTIVE,
    DEPRECATED,
    REMOVED;

    private static final Map<TagStatus, Set<TagStatus>> TRANSITIONS = new EnumMap<>(TagStatus.class);

    static {
        TRANSITIONS.put(ACTIVE, EnumSet.of(DEPRECATED));
        TRANSITIONS.put(DEPRECATED, EnumSet.of(ACTIVE, REMOVED));
        TRANSITIONS.put(REMOVED, EnumSet.noneOf(TagStatus.class));
    }

    public static TagStatus initial() {
        return ACTIVE;
    }

    public static TagStatus parse(String value) {
        if (Strings.isBlank(value)) {
            throw new ValidationException("status", "must not be blank");
        }
        try {
            return valueOf(value.trim().toUpperCase(Locale.ROOT).replace('-', '_'));
        } catch (IllegalArgumentException e) {
            throw new ValidationException("status", "unknown status '" + value + "'");
        }
    }

    public boolean canTransitionTo(TagStatus target) {
        return TRANSITIONS.get(this).contains(target);
    }

    public Set<TagStatus> nextStatuses() {
        return Collections.unmodifiableSet(TRANSITIONS.get(this));
    }

    public boolean isTerminal() {
        return TRANSITIONS.get(this).isEmpty();
    }

}
