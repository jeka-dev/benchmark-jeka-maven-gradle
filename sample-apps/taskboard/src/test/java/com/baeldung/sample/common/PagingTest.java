package com.baeldung.sample.common;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PagingTest {

    @Test
    void defaultsAreApplied() {
        PageRequest request = PageRequest.defaults();
        assertThat(request).isEqualTo(new PageRequest(0, PageRequest.DEFAULT_SIZE, "id", SortDirection.ASC));
        assertThat(request.offset()).isZero();
    }

    @Test
    void explicitValuesAreKept() {
        PageRequest request = PageRequest.of(2, 10, " name ", "DESC");
        assertThat(request).isEqualTo(new PageRequest(2, 10, "name", SortDirection.DESC));
        assertThat(request.offset()).isEqualTo(20);
    }

    @Test
    void invalidPagingIsRejected() {
        assertThatThrownBy(() -> PageRequest.of(-1, 0, null, null))
                .isInstanceOfSatisfying(ValidationException.class, e -> assertThat(e.errors())
                        .extracting(FieldError::field).containsExactly("page", "size"));
        assertThatThrownBy(() -> PageRequest.of(0, PageRequest.MAX_SIZE + 1, null, null))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void sortDirectionParsing() {
        assertThat(SortDirection.parse(null)).isEqualTo(SortDirection.ASC);
        assertThat(SortDirection.parse(" ")).isEqualTo(SortDirection.ASC);
        assertThat(SortDirection.parse("Ascending")).isEqualTo(SortDirection.ASC);
        assertThat(SortDirection.parse("descending")).isEqualTo(SortDirection.DESC);
        assertThatThrownBy(() -> SortDirection.parse("sideways")).isInstanceOf(ValidationException.class);
    }

    @Test
    void pageSlicesAndMapsItems() {
        List<Integer> items = IntStream.rangeClosed(1, 5).boxed().toList();
        Page<String> page = Page.of(items, PageRequest.of(1, 2, null, null)).map(i -> "#" + i);
        assertThat(page.content()).containsExactly("#3", "#4");
        assertThat(page.totalElements()).isEqualTo(5);
        assertThat(page.totalPages()).isEqualTo(3);
        assertThat(Page.of(items, PageRequest.of(9, 2, null, null)).content()).isEmpty();
        assertThat(Page.of(List.of(), PageRequest.defaults()).totalPages()).isZero();
    }

    @Test
    void sortingResolvesComparators() {
        Map<String, Comparator<String>> fields = Map.of("length", Comparator.comparing(String::length));
        List<String> values = List.of("ccc", "a", "bb");
        assertThat(values.stream().sorted(Sorting.comparator(fields, PageRequest.of(0, 10, "length", "asc"))).toList())
                .containsExactly("a", "bb", "ccc");
        assertThat(values.stream().sorted(Sorting.comparator(fields, PageRequest.of(0, 10, "length", "desc"))).toList())
                .containsExactly("ccc", "bb", "a");
        assertThatThrownBy(() -> Sorting.comparator(fields, PageRequest.of(0, 10, "color", null)))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("unsupported sort field 'color'");
    }

}
