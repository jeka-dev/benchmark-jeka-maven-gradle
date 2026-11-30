package com.baeldung.sample.comment;

import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import com.baeldung.sample.common.Strings;
import com.baeldung.sample.common.ValidationException;

/**
 * Lifecycle of a {@link Comment}, with the allowed transitions between statuses.
 */
public enum CommentStatus {

    PUBLISHED,
    HIDDEN,
    DELETED;

    private static final Map<CommentStatus, Set<CommentStatus>> TRANSITIONS = new EnumMap<>(CommentStatus.class);

    static {
        TRANSITIONS.put(PUBLISHED, EnumSet.of(HIDDEN, DELETED));
        TRANSITIONS.put(HIDDEN, EnumSet.of(PUBLISHED, DELETED));
        TRANSITIONS.put(DELETED, EnumSet.noneOf(CommentStatus.class));
    }

    public static CommentStatus initial() {
        return PUBLISHED;
    }

    public static CommentStatus parse(String value) {
        if (Strings.isBlank(value)) {
            throw new ValidationException("status", "must not be blank");
        }
        try {
            return valueOf(value.trim().toUpperCase(Locale.ROOT).replace('-', '_'));
        } catch (IllegalArgumentException e) {
            throw new ValidationException("status", "unknown status '" + value + "'");
        }
    }

    public boolean canTransitionTo(CommentStatus target) {
        return TRANSITIONS.get(this).contains(target);
    }

    public Set<CommentStatus> nextStatuses() {
        return Collections.unmodifiableSet(TRANSITIONS.get(this));
    }

    public boolean isTerminal() {
        return TRANSITIONS.get(this).isEmpty();
    }

}
