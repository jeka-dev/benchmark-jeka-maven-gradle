package com.baeldung.sample.common;

import java.util.Locale;

public enum SortDirection {

    ASC,
    DESC;

    public static SortDirection parse(String value) {
        if (Strings.isBlank(value)) {
            return ASC;
        }
        return switch (value.trim().toLowerCase(Locale.ROOT)) {
            case "asc", "ascending" -> ASC;
            case "desc", "descending" -> DESC;
            default -> throw new ValidationException("direction", "must be 'asc' or 'desc'");
        };
    }

}
