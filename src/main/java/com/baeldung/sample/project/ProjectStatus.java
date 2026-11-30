package com.baeldung.sample.project;

import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import com.baeldung.sample.common.Strings;
import com.baeldung.sample.common.ValidationException;

/**
 * Lifecycle of a {@link Project}, with the allowed transitions between statuses.
 */
public enum ProjectStatus {

    DRAFT,
    ACTIVE,
    ON_HOLD,
    COMPLETED,
    CANCELLED;

    private static final Map<ProjectStatus, Set<ProjectStatus>> TRANSITIONS = new EnumMap<>(ProjectStatus.class);

    static {
        TRANSITIONS.put(DRAFT, EnumSet.of(ACTIVE, CANCELLED));
        TRANSITIONS.put(ACTIVE, EnumSet.of(ON_HOLD, COMPLETED, CANCELLED));
        TRANSITIONS.put(ON_HOLD, EnumSet.of(ACTIVE, CANCELLED));
        TRANSITIONS.put(COMPLETED, EnumSet.noneOf(ProjectStatus.class));
        TRANSITIONS.put(CANCELLED, EnumSet.noneOf(ProjectStatus.class));
    }

    public static ProjectStatus initial() {
        return DRAFT;
    }

    public static ProjectStatus parse(String value) {
        if (Strings.isBlank(value)) {
            throw new ValidationException("status", "must not be blank");
        }
        try {
            return valueOf(value.trim().toUpperCase(Locale.ROOT).replace('-', '_'));
        } catch (IllegalArgumentException e) {
            throw new ValidationException("status", "unknown status '" + value + "'");
        }
    }

    public boolean canTransitionTo(ProjectStatus target) {
        return TRANSITIONS.get(this).contains(target);
    }

    public Set<ProjectStatus> nextStatuses() {
        return Collections.unmodifiableSet(TRANSITIONS.get(this));
    }

    public boolean isTerminal() {
        return TRANSITIONS.get(this).isEmpty();
    }

}
