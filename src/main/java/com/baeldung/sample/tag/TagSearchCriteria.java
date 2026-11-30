package com.baeldung.sample.tag;

import com.baeldung.sample.common.Strings;

public record TagSearchCriteria(String text, TagStatus status) {

    public static TagSearchCriteria of(String text, String status) {
        return new TagSearchCriteria(Strings.trimToNull(text), Strings.isBlank(status) ? null : TagStatus.parse(status));
    }

    public static TagSearchCriteria all() {
        return new TagSearchCriteria(null, null);
    }

    public boolean matches(Tag entity) {
        if (status != null && entity.status() != status) {
            return false;
        }
        if (Strings.isBlank(text)) {
            return true;
        }
        return Strings.containsIgnoreCase(entity.label(), text) ||
                Strings.containsIgnoreCase(entity.color(), text);
    }

}
