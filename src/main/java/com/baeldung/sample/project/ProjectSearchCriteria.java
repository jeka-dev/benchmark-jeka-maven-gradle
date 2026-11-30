package com.baeldung.sample.project;

import com.baeldung.sample.common.Strings;

public record ProjectSearchCriteria(String text, ProjectStatus status) {

    public static ProjectSearchCriteria of(String text, String status) {
        return new ProjectSearchCriteria(Strings.trimToNull(text), Strings.isBlank(status) ? null : ProjectStatus.parse(status));
    }

    public static ProjectSearchCriteria all() {
        return new ProjectSearchCriteria(null, null);
    }

    public boolean matches(Project entity) {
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
