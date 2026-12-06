package com.baeldung.sample.common;

import java.util.List;
import java.util.function.Function;

public record Page<T>(List<T> content, int page, int size, long totalElements, int totalPages) {

    public static <T> Page<T> of(List<T> items, PageRequest request) {
        int from = Math.min(request.offset(), items.size());
        int to = Math.min(from + request.size(), items.size());
        int totalPages = (int) Math.ceil((double) items.size() / request.size());
        return new Page<>(List.copyOf(items.subList(from, to)), request.page(), request.size(), items.size(), totalPages);
    }

    public <R> Page<R> map(Function<? super T, ? extends R> mapper) {
        List<R> mapped = content.stream().<R>map(mapper).toList();
        return new Page<>(mapped, page, size, totalElements, totalPages);
    }

}
