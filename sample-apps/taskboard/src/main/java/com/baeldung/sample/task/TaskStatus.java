package com.baeldung.sample.task;

import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import com.baeldung.sample.common.Strings;
import com.baeldung.sample.common.ValidationException;

/**
 * Lifecycle of a {@link Task}, with the allowed transitions between statuses.
 */
public enum TaskStatus {

    TODO,
    IN_PROGRESS,
    DONE,
    CANCELLED,
    ARCHIVED;

    private static final Map<TaskStatus, Set<TaskStatus>> TRANSITIONS = new EnumMap<>(TaskStatus.class);

    static {
        TRANSITIONS.put(TODO, EnumSet.of(IN_PROGRESS, CANCELLED));
        TRANSITIONS.put(IN_PROGRESS, EnumSet.of(TODO, DONE, CANCELLED));
        TRANSITIONS.put(DONE, EnumSet.of(ARCHIVED));
        TRANSITIONS.put(CANCELLED, EnumSet.of(ARCHIVED));
        TRANSITIONS.put(ARCHIVED, EnumSet.noneOf(TaskStatus.class));
    }

    public static TaskStatus initial() {
        return TODO;
    }

    public static TaskStatus parse(String value) {
        if (Strings.isBlank(value)) {
            throw new ValidationException("status", "must not be blank");
        }
        try {
            return valueOf(value.trim().toUpperCase(Locale.ROOT).replace('-', '_'));
        } catch (IllegalArgumentException e) {
            throw new ValidationException("status", "unknown status '" + value + "'");
        }
    }

    public boolean canTransitionTo(TaskStatus target) {
        return TRANSITIONS.get(this).contains(target);
    }

    public Set<TaskStatus> nextStatuses() {
        return Collections.unmodifiableSet(TRANSITIONS.get(this));
    }

    public boolean isTerminal() {
        return TRANSITIONS.get(this).isEmpty();
    }

}
