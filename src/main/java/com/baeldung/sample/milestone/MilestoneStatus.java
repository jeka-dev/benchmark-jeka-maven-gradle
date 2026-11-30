package com.baeldung.sample.milestone;

import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import com.baeldung.sample.common.Strings;
import com.baeldung.sample.common.ValidationException;

/**
 * Lifecycle of a {@link Milestone}, with the allowed transitions between statuses.
 */
public enum MilestoneStatus {

    PLANNED,
    IN_PROGRESS,
    REACHED,
    MISSED,
    DROPPED;

    private static final Map<MilestoneStatus, Set<MilestoneStatus>> TRANSITIONS = new EnumMap<>(MilestoneStatus.class);

    static {
        TRANSITIONS.put(PLANNED, EnumSet.of(IN_PROGRESS, DROPPED));
        TRANSITIONS.put(IN_PROGRESS, EnumSet.of(REACHED, MISSED));
        TRANSITIONS.put(REACHED, EnumSet.noneOf(MilestoneStatus.class));
        TRANSITIONS.put(MISSED, EnumSet.noneOf(MilestoneStatus.class));
        TRANSITIONS.put(DROPPED, EnumSet.noneOf(MilestoneStatus.class));
    }

    public static MilestoneStatus initial() {
        return PLANNED;
    }

    public static MilestoneStatus parse(String value) {
        if (Strings.isBlank(value)) {
            throw new ValidationException("status", "must not be blank");
        }
        try {
            return valueOf(value.trim().toUpperCase(Locale.ROOT).replace('-', '_'));
        } catch (IllegalArgumentException e) {
            throw new ValidationException("status", "unknown status '" + value + "'");
        }
    }

    public boolean canTransitionTo(MilestoneStatus target) {
        return TRANSITIONS.get(this).contains(target);
    }

    public Set<MilestoneStatus> nextStatuses() {
        return Collections.unmodifiableSet(TRANSITIONS.get(this));
    }

    public boolean isTerminal() {
        return TRANSITIONS.get(this).isEmpty();
    }

}
