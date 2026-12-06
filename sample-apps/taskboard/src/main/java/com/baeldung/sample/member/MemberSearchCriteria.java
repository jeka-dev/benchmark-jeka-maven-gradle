package com.baeldung.sample.member;

import com.baeldung.sample.common.Strings;

public record MemberSearchCriteria(String text, MemberStatus status) {

    public static MemberSearchCriteria of(String text, String status) {
        return new MemberSearchCriteria(Strings.trimToNull(text), Strings.isBlank(status) ? null : MemberStatus.parse(status));
    }

    public static MemberSearchCriteria all() {
        return new MemberSearchCriteria(null, null);
    }

    public boolean matches(Member entity) {
        if (status != null && entity.status() != status) {
            return false;
        }
        if (Strings.isBlank(text)) {
            return true;
        }
        return Strings.containsIgnoreCase(entity.firstName(), text) ||
                Strings.containsIgnoreCase(entity.lastName(), text) ||
                Strings.containsIgnoreCase(entity.email(), text) ||
                Strings.containsIgnoreCase(entity.phone(), text);
    }

}
