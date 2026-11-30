package com.baeldung.sample.common;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ValidatorTest {

    @Test
    void validValuesProduceNoError() {
        Validator validator = Validator.create()
                .notNull("a", 1)
                .notBlank("b", "x")
                .notBlankIfPresent("c", null)
                .notBlankIfPresent("c", "x")
                .maxLength("d", "abc", 3)
                .maxLength("d", null, 3)
                .email("e", "john@example.com")
                .email("e", null)
                .min("f", 5, 5)
                .min("f", null, 5)
                .max("g", new BigDecimal("9.99"), 10)
                .max("g", null, 10)
                .notBefore("h", LocalDate.of(2026, 1, 2), LocalDate.of(2026, 1, 1))
                .notBefore("h", null, LocalDate.of(2026, 1, 1))
                .notBefore("h", LocalDate.of(2026, 1, 1), null);
        assertThat(validator.hasErrors()).isFalse();
        validator.throwIfInvalid();
    }

    @Test
    void invalidValuesAreAllReported() {
        Validator validator = Validator.create()
                .notNull("a", null)
                .notBlank("b", " ")
                .notBlankIfPresent("c", "")
                .maxLength("d", "abcd", 3)
                .email("e", "john.example.com")
                .min("f", 4L, 5)
                .max("g", new BigDecimal("10.01"), 10)
                .notBefore("h", LocalDate.of(2025, 12, 31), LocalDate.of(2026, 1, 1));
        assertThat(validator.errors()).extracting(FieldError::field)
                .containsExactly("a", "b", "c", "d", "e", "f", "g", "h");
        assertThatThrownBy(validator::throwIfInvalid)
                .isInstanceOf(ValidationException.class)
                .hasMessageStartingWith("Invalid request: a must not be null");
    }

}
