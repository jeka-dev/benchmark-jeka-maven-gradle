package com.baeldung.sample.comment;

import com.baeldung.sample.common.Strings;

public record CommentSearchCriteria(String text, CommentStatus status) {

    public static CommentSearchCriteria of(String text, String status) {
        return new CommentSearchCriteria(Strings.trimToNull(text), Strings.isBlank(status) ? null : CommentStatus.parse(status));
    }

    public static CommentSearchCriteria all() {
        return new CommentSearchCriteria(null, null);
    }

    public boolean matches(Comment entity) {
        if (status != null && entity.status() != status) {
            return false;
        }
        if (Strings.isBlank(text)) {
            return true;
        }
        return Strings.containsIgnoreCase(entity.author(), text) ||
                Strings.containsIgnoreCase(entity.content(), text);
    }

}
