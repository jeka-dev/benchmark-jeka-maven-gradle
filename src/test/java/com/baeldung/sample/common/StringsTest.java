package com.baeldung.sample.common;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class StringsTest {

    @Test
    void blankDetection() {
        assertThat(Strings.isBlank(null)).isTrue();
        assertThat(Strings.isBlank(" \t")).isTrue();
        assertThat(Strings.isBlank("a")).isFalse();
    }

    @Test
    void trimToNull() {
        assertThat(Strings.trimToNull(null)).isNull();
        assertThat(Strings.trimToNull("   ")).isNull();
        assertThat(Strings.trimToNull(" a ")).isEqualTo("a");
    }

    @Test
    void containsIgnoreCase() {
        assertThat(Strings.containsIgnoreCase("Hello World", " WORLD ")).isTrue();
        assertThat(Strings.containsIgnoreCase("Hello", "bye")).isFalse();
        assertThat(Strings.containsIgnoreCase(null, "a")).isFalse();
        assertThat(Strings.containsIgnoreCase("a", null)).isFalse();
    }

}
