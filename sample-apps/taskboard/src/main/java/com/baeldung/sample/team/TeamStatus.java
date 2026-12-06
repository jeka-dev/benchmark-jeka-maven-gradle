package com.baeldung.sample.team;

import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import com.baeldung.sample.common.Strings;
import com.baeldung.sample.common.ValidationException;

/**
 * Lifecycle of a {@link Team}, with the allowed transitions between statuses.
 */
public enum TeamStatus {

    FORMING,
    ACTIVE,
    DISBANDED;

    private static final Map<TeamStatus, Set<TeamStatus>> TRANSITIONS = new EnumMap<>(TeamStatus.class);

    static {
        TRANSITIONS.put(FORMING, EnumSet.of(ACTIVE, DISBANDED));
        TRANSITIONS.put(ACTIVE, EnumSet.of(DISBANDED));
        TRANSITIONS.put(DISBANDED, EnumSet.noneOf(TeamStatus.class));
    }

    public static TeamStatus initial() {
        return FORMING;
    }

    public static TeamStatus parse(String value) {
        if (Strings.isBlank(value)) {
            throw new ValidationException("status", "must not be blank");
        }
        try {
            return valueOf(value.trim().toUpperCase(Locale.ROOT).replace('-', '_'));
        } catch (IllegalArgumentException e) {
            throw new ValidationException("status", "unknown status '" + value + "'");
        }
    }

    public boolean canTransitionTo(TeamStatus target) {
        return TRANSITIONS.get(this).contains(target);
    }

    public Set<TeamStatus> nextStatuses() {
        return Collections.unmodifiableSet(TRANSITIONS.get(this));
    }

    public boolean isTerminal() {
        return TRANSITIONS.get(this).isEmpty();
    }

}
