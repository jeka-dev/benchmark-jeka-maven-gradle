package com.baeldung.sample.member;

import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import com.baeldung.sample.common.Strings;
import com.baeldung.sample.common.ValidationException;

/**
 * Lifecycle of a {@link Member}, with the allowed transitions between statuses.
 */
public enum MemberStatus {

    INVITED,
    ACTIVE,
    SUSPENDED,
    REVOKED,
    LEFT;

    private static final Map<MemberStatus, Set<MemberStatus>> TRANSITIONS = new EnumMap<>(MemberStatus.class);

    static {
        TRANSITIONS.put(INVITED, EnumSet.of(ACTIVE, REVOKED));
        TRANSITIONS.put(ACTIVE, EnumSet.of(SUSPENDED, LEFT));
        TRANSITIONS.put(SUSPENDED, EnumSet.of(ACTIVE, LEFT));
        TRANSITIONS.put(REVOKED, EnumSet.noneOf(MemberStatus.class));
        TRANSITIONS.put(LEFT, EnumSet.noneOf(MemberStatus.class));
    }

    public static MemberStatus initial() {
        return INVITED;
    }

    public static MemberStatus parse(String value) {
        if (Strings.isBlank(value)) {
            throw new ValidationException("status", "must not be blank");
        }
        try {
            return valueOf(value.trim().toUpperCase(Locale.ROOT).replace('-', '_'));
        } catch (IllegalArgumentException e) {
            throw new ValidationException("status", "unknown status '" + value + "'");
        }
    }

    public boolean canTransitionTo(MemberStatus target) {
        return TRANSITIONS.get(this).contains(target);
    }

    public Set<MemberStatus> nextStatuses() {
        return Collections.unmodifiableSet(TRANSITIONS.get(this));
    }

    public boolean isTerminal() {
        return TRANSITIONS.get(this).isEmpty();
    }

}
