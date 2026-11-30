package com.baeldung.sample.attachment;

import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import com.baeldung.sample.common.Strings;
import com.baeldung.sample.common.ValidationException;

/**
 * Lifecycle of a {@link Attachment}, with the allowed transitions between statuses.
 */
public enum AttachmentStatus {

    UPLOADING,
    AVAILABLE,
    QUARANTINED,
    FAILED,
    DELETED;

    private static final Map<AttachmentStatus, Set<AttachmentStatus>> TRANSITIONS = new EnumMap<>(AttachmentStatus.class);

    static {
        TRANSITIONS.put(UPLOADING, EnumSet.of(AVAILABLE, FAILED));
        TRANSITIONS.put(AVAILABLE, EnumSet.of(QUARANTINED, DELETED));
        TRANSITIONS.put(QUARANTINED, EnumSet.of(AVAILABLE, DELETED));
        TRANSITIONS.put(FAILED, EnumSet.noneOf(AttachmentStatus.class));
        TRANSITIONS.put(DELETED, EnumSet.noneOf(AttachmentStatus.class));
    }

    public static AttachmentStatus initial() {
        return UPLOADING;
    }

    public static AttachmentStatus parse(String value) {
        if (Strings.isBlank(value)) {
            throw new ValidationException("status", "must not be blank");
        }
        try {
            return valueOf(value.trim().toUpperCase(Locale.ROOT).replace('-', '_'));
        } catch (IllegalArgumentException e) {
            throw new ValidationException("status", "unknown status '" + value + "'");
        }
    }

    public boolean canTransitionTo(AttachmentStatus target) {
        return TRANSITIONS.get(this).contains(target);
    }

    public Set<AttachmentStatus> nextStatuses() {
        return Collections.unmodifiableSet(TRANSITIONS.get(this));
    }

    public boolean isTerminal() {
        return TRANSITIONS.get(this).isEmpty();
    }

}
