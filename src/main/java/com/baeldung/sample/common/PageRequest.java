package com.baeldung.sample.common;

public record PageRequest(int page, int size, String sort, SortDirection direction) {

    public static final int DEFAULT_SIZE = 20;

    public static final int MAX_SIZE = 100;

    public static final String DEFAULT_SORT = "id";

    public static PageRequest of(Integer page, Integer size, String sort, String direction) {
        int pageNumber = page == null ? 0 : page;
        int pageSize = size == null ? DEFAULT_SIZE : size;
        Validator.create()
                .check(pageNumber >= 0, "page", "must be greater than or equal to 0")
                .check(pageSize >= 1 && pageSize <= MAX_SIZE, "size", "must be between 1 and " + MAX_SIZE)
                .throwIfInvalid();
        String sortField = Strings.isBlank(sort) ? DEFAULT_SORT : sort.trim();
        return new PageRequest(pageNumber, pageSize, sortField, SortDirection.parse(direction));
    }

    public static PageRequest defaults() {
        return of(null, null, null, null);
    }

    public int offset() {
        return page * size;
    }

}
