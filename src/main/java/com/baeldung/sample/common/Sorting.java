package com.baeldung.sample.common;

import java.util.Comparator;
import java.util.Map;
import java.util.TreeSet;

public final class Sorting {

    private Sorting() {
    }

    public static <T> Comparator<T> comparator(Map<String, Comparator<T>> sortableFields, PageRequest request) {
        Comparator<T> comparator = sortableFields.get(request.sort());
        if (comparator == null) {
            throw new ValidationException("sort", "unsupported sort field '%s', expected one of %s"
                    .formatted(request.sort(), new TreeSet<>(sortableFields.keySet())));
        }
        return request.direction() == SortDirection.DESC ? comparator.reversed() : comparator;
    }

}
