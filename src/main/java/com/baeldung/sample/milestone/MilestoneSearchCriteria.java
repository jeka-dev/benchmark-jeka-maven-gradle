package com.baeldung.sample.milestone;

import com.baeldung.sample.common.Strings;

public record MilestoneSearchCriteria(String text, MilestoneStatus status) {

    public static MilestoneSearchCriteria of(String text, String status) {
        return new MilestoneSearchCriteria(Strings.trimToNull(text), Strings.isBlank(status) ? null : MilestoneStatus.parse(status));
    }

    public static MilestoneSearchCriteria all() {
        return new MilestoneSearchCriteria(null, null);
    }

    public boolean matches(Milestone entity) {
        if (status != null && entity.status() != status) {
            return false;
        }
        if (Strings.isBlank(text)) {
            return true;
        }
        return Strings.containsIgnoreCase(entity.title(), text) ||
                Strings.containsIgnoreCase(entity.description(), text);
    }

}
