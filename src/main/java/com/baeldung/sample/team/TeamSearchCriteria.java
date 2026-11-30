package com.baeldung.sample.team;

import com.baeldung.sample.common.Strings;

public record TeamSearchCriteria(String text, TeamStatus status) {

    public static TeamSearchCriteria of(String text, String status) {
        return new TeamSearchCriteria(Strings.trimToNull(text), Strings.isBlank(status) ? null : TeamStatus.parse(status));
    }

    public static TeamSearchCriteria all() {
        return new TeamSearchCriteria(null, null);
    }

    public boolean matches(Team entity) {
        if (status != null && entity.status() != status) {
            return false;
        }
        if (Strings.isBlank(text)) {
            return true;
        }
        return Strings.containsIgnoreCase(entity.name(), text) ||
                Strings.containsIgnoreCase(entity.description(), text);
    }

}
