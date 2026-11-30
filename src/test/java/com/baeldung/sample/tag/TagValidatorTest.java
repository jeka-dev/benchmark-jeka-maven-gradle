package com.baeldung.sample.tag;



import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;

import com.baeldung.sample.common.FieldError;
import com.baeldung.sample.common.ValidationException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TagValidatorTest {

    private final TagValidator validator = new TagValidator();

    @Test
    void acceptsValidRequests() {
        assertThatCode(() -> validator.validateCreate(TagFixtures.validCreateRequest(1))).doesNotThrowAnyException();
        assertThatCode(() -> validator.validateCreate(TagFixtures.requiredOnlyCreateRequest(1))).doesNotThrowAnyException();
        assertThatCode(() -> validator.validateUpdate(TagFixtures.fullUpdateRequest())).doesNotThrowAnyException();
        assertThatCode(() -> validator.validateUpdate(TagFixtures.emptyUpdateRequest())).doesNotThrowAnyException();
    }

    @Test
    void createRejectsLabelNull() {
        int i = 1;
        var request = new TagCreateRequest(null, "#%06d".formatted(i), (long) (0 + i));
        assertInvalid(() -> validator.validateCreate(request), "label");
    }

    @Test
    void createRejectsLabelBlank() {
        int i = 1;
        var request = new TagCreateRequest("   ", "#%06d".formatted(i), (long) (0 + i));
        assertInvalid(() -> validator.validateCreate(request), "label");
    }

    @Test
    void createRejectsLabelTooLong() {
        int i = 1;
        var request = new TagCreateRequest("x".repeat(41), "#%06d".formatted(i), (long) (0 + i));
        assertInvalid(() -> validator.validateCreate(request), "label");
    }

    @Test
    void createRejectsColorNull() {
        int i = 1;
        var request = new TagCreateRequest("label " + i, null, (long) (0 + i));
        assertInvalid(() -> validator.validateCreate(request), "color");
    }

    @Test
    void createRejectsColorBlank() {
        int i = 1;
        var request = new TagCreateRequest("label " + i, "   ", (long) (0 + i));
        assertInvalid(() -> validator.validateCreate(request), "color");
    }

    @Test
    void createRejectsColorTooLong() {
        int i = 1;
        var request = new TagCreateRequest("label " + i, "x".repeat(8), (long) (0 + i));
        assertInvalid(() -> validator.validateCreate(request), "color");
    }

    @Test
    void createRejectsUsageCountBelowMinimum() {
        int i = 1;
        var request = new TagCreateRequest("label " + i, "#%06d".formatted(i), -1L);
        assertInvalid(() -> validator.validateCreate(request), "usageCount");
    }

    @Test
    void updateRejectsLabelBlank() {
        var request = new TagUpdateRequest("   ", "#ffffff", 0L);
        assertInvalid(() -> validator.validateUpdate(request), "label");
    }

    @Test
    void updateRejectsLabelTooLong() {
        var request = new TagUpdateRequest("x".repeat(41), "#ffffff", 0L);
        assertInvalid(() -> validator.validateUpdate(request), "label");
    }

    @Test
    void updateRejectsColorBlank() {
        var request = new TagUpdateRequest("updated label", "   ", 0L);
        assertInvalid(() -> validator.validateUpdate(request), "color");
    }

    @Test
    void updateRejectsColorTooLong() {
        var request = new TagUpdateRequest("updated label", "x".repeat(8), 0L);
        assertInvalid(() -> validator.validateUpdate(request), "color");
    }

    @Test
    void updateRejectsUsageCountBelowMinimum() {
        var request = new TagUpdateRequest("updated label", "#ffffff", -1L);
        assertInvalid(() -> validator.validateUpdate(request), "usageCount");
    }

    private static void assertInvalid(ThrowingCallable call, String field) {
        assertThatThrownBy(call).isInstanceOfSatisfying(ValidationException.class,
                e -> assertThat(e.errors()).extracting(FieldError::field).contains(field));
    }

}
