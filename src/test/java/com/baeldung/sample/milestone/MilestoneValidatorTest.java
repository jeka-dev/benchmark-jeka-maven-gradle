package com.baeldung.sample.milestone;

import java.time.LocalDate;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;

import com.baeldung.sample.common.FieldError;
import com.baeldung.sample.common.ValidationException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MilestoneValidatorTest {

    private final MilestoneValidator validator = new MilestoneValidator();

    @Test
    void acceptsValidRequests() {
        assertThatCode(() -> validator.validateCreate(MilestoneFixtures.validCreateRequest(1))).doesNotThrowAnyException();
        assertThatCode(() -> validator.validateCreate(MilestoneFixtures.requiredOnlyCreateRequest(1))).doesNotThrowAnyException();
        assertThatCode(() -> validator.validateUpdate(MilestoneFixtures.fullUpdateRequest())).doesNotThrowAnyException();
        assertThatCode(() -> validator.validateUpdate(MilestoneFixtures.emptyUpdateRequest())).doesNotThrowAnyException();
    }

    @Test
    void createRejectsTitleNull() {
        int i = 1;
        var request = new MilestoneCreateRequest(null, "description " + i, LocalDate.of(2026, 3, 1).plusDays(i), 0 + (i % 101), i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "title");
    }

    @Test
    void createRejectsTitleBlank() {
        int i = 1;
        var request = new MilestoneCreateRequest("   ", "description " + i, LocalDate.of(2026, 3, 1).plusDays(i), 0 + (i % 101), i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "title");
    }

    @Test
    void createRejectsTitleTooLong() {
        int i = 1;
        var request = new MilestoneCreateRequest("x".repeat(121), "description " + i, LocalDate.of(2026, 3, 1).plusDays(i), 0 + (i % 101), i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "title");
    }

    @Test
    void createRejectsDescriptionTooLong() {
        int i = 1;
        var request = new MilestoneCreateRequest("title " + i, "x".repeat(2001), LocalDate.of(2026, 3, 1).plusDays(i), 0 + (i % 101), i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "description");
    }

    @Test
    void createRejectsTargetDateNull() {
        int i = 1;
        var request = new MilestoneCreateRequest("title " + i, "description " + i, null, 0 + (i % 101), i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "targetDate");
    }

    @Test
    void createRejectsProgressBelowMinimum() {
        int i = 1;
        var request = new MilestoneCreateRequest("title " + i, "description " + i, LocalDate.of(2026, 3, 1).plusDays(i), -1, i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "progress");
    }

    @Test
    void createRejectsProgressAboveMaximum() {
        int i = 1;
        var request = new MilestoneCreateRequest("title " + i, "description " + i, LocalDate.of(2026, 3, 1).plusDays(i), 101, i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "progress");
    }

    @Test
    void updateRejectsTitleBlank() {
        var request = new MilestoneUpdateRequest("   ", "updated description", LocalDate.of(2027, 1, 1), 0, true);
        assertInvalid(() -> validator.validateUpdate(request), "title");
    }

    @Test
    void updateRejectsTitleTooLong() {
        var request = new MilestoneUpdateRequest("x".repeat(121), "updated description", LocalDate.of(2027, 1, 1), 0, true);
        assertInvalid(() -> validator.validateUpdate(request), "title");
    }

    @Test
    void updateRejectsDescriptionTooLong() {
        var request = new MilestoneUpdateRequest("updated title", "x".repeat(2001), LocalDate.of(2027, 1, 1), 0, true);
        assertInvalid(() -> validator.validateUpdate(request), "description");
    }

    @Test
    void updateRejectsProgressBelowMinimum() {
        var request = new MilestoneUpdateRequest("updated title", "updated description", LocalDate.of(2027, 1, 1), -1, true);
        assertInvalid(() -> validator.validateUpdate(request), "progress");
    }

    @Test
    void updateRejectsProgressAboveMaximum() {
        var request = new MilestoneUpdateRequest("updated title", "updated description", LocalDate.of(2027, 1, 1), 101, true);
        assertInvalid(() -> validator.validateUpdate(request), "progress");
    }

    private static void assertInvalid(ThrowingCallable call, String field) {
        assertThatThrownBy(call).isInstanceOfSatisfying(ValidationException.class,
                e -> assertThat(e.errors()).extracting(FieldError::field).contains(field));
    }

}
