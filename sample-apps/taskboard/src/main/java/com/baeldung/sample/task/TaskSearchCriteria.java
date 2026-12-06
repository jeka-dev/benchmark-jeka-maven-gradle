package com.baeldung.sample.task;

import com.baeldung.sample.common.Strings;

public record TaskSearchCriteria(String text, TaskStatus status) {

    public static TaskSearchCriteria of(String text, String status) {
        return new TaskSearchCriteria(Strings.trimToNull(text), Strings.isBlank(status) ? null : TaskStatus.parse(status));
    }

    public static TaskSearchCriteria all() {
        return new TaskSearchCriteria(null, null);
    }

    public boolean matches(Task entity) {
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
