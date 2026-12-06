package com.baeldung.sample.notification;

import com.baeldung.sample.common.Strings;

public record NotificationSearchCriteria(String text, NotificationStatus status) {

    public static NotificationSearchCriteria of(String text, String status) {
        return new NotificationSearchCriteria(Strings.trimToNull(text), Strings.isBlank(status) ? null : NotificationStatus.parse(status));
    }

    public static NotificationSearchCriteria all() {
        return new NotificationSearchCriteria(null, null);
    }

    public boolean matches(Notification entity) {
        if (status != null && entity.status() != status) {
            return false;
        }
        if (Strings.isBlank(text)) {
            return true;
        }
        return Strings.containsIgnoreCase(entity.recipient(), text) ||
                Strings.containsIgnoreCase(entity.subject(), text) ||
                Strings.containsIgnoreCase(entity.body(), text);
    }

}
