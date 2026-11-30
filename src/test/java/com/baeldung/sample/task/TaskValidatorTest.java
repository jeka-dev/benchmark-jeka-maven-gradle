package com.baeldung.sample.task;

import java.time.LocalDate;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;

import com.baeldung.sample.common.FieldError;
import com.baeldung.sample.common.ValidationException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TaskValidatorTest {

    private final TaskValidator validator = new TaskValidator();

    @Test
    void acceptsValidRequests() {
        assertThatCode(() -> validator.validateCreate(TaskFixtures.validCreateRequest(1))).doesNotThrowAnyException();
        assertThatCode(() -> validator.validateCreate(TaskFixtures.requiredOnlyCreateRequest(1))).doesNotThrowAnyException();
        assertThatCode(() -> validator.validateUpdate(TaskFixtures.fullUpdateRequest())).doesNotThrowAnyException();
        assertThatCode(() -> validator.validateUpdate(TaskFixtures.emptyUpdateRequest())).doesNotThrowAnyException();
    }

    @Test
    void createRejectsTitleNull() {
        int i = 1;
        var request = new TaskCreateRequest(null, "description " + i, 1 + (i % 5), 0 + (i % 501), LocalDate.of(2026, 3, 1).plusDays(i), i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "title");
    }

    @Test
    void createRejectsTitleBlank() {
        int i = 1;
        var request = new TaskCreateRequest("   ", "description " + i, 1 + (i % 5), 0 + (i % 501), LocalDate.of(2026, 3, 1).plusDays(i), i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "title");
    }

    @Test
    void createRejectsTitleTooLong() {
        int i = 1;
        var request = new TaskCreateRequest("x".repeat(121), "description " + i, 1 + (i % 5), 0 + (i % 501), LocalDate.of(2026, 3, 1).plusDays(i), i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "title");
    }

    @Test
    void createRejectsDescriptionTooLong() {
        int i = 1;
        var request = new TaskCreateRequest("title " + i, "x".repeat(2001), 1 + (i % 5), 0 + (i % 501), LocalDate.of(2026, 3, 1).plusDays(i), i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "description");
    }

    @Test
    void createRejectsPriorityNull() {
        int i = 1;
        var request = new TaskCreateRequest("title " + i, "description " + i, null, 0 + (i % 501), LocalDate.of(2026, 3, 1).plusDays(i), i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "priority");
    }

    @Test
    void createRejectsPriorityBelowMinimum() {
        int i = 1;
        var request = new TaskCreateRequest("title " + i, "description " + i, 0, 0 + (i % 501), LocalDate.of(2026, 3, 1).plusDays(i), i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "priority");
    }

    @Test
    void createRejectsPriorityAboveMaximum() {
        int i = 1;
        var request = new TaskCreateRequest("title " + i, "description " + i, 6, 0 + (i % 501), LocalDate.of(2026, 3, 1).plusDays(i), i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "priority");
    }

    @Test
    void createRejectsEstimatedHoursBelowMinimum() {
        int i = 1;
        var request = new TaskCreateRequest("title " + i, "description " + i, 1 + (i % 5), -1, LocalDate.of(2026, 3, 1).plusDays(i), i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "estimatedHours");
    }

    @Test
    void createRejectsEstimatedHoursAboveMaximum() {
        int i = 1;
        var request = new TaskCreateRequest("title " + i, "description " + i, 1 + (i % 5), 501, LocalDate.of(2026, 3, 1).plusDays(i), i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "estimatedHours");
    }

    @Test
    void updateRejectsTitleBlank() {
        var request = new TaskUpdateRequest("   ", "updated description", 1, 0, LocalDate.of(2027, 1, 1), true);
        assertInvalid(() -> validator.validateUpdate(request), "title");
    }

    @Test
    void updateRejectsTitleTooLong() {
        var request = new TaskUpdateRequest("x".repeat(121), "updated description", 1, 0, LocalDate.of(2027, 1, 1), true);
        assertInvalid(() -> validator.validateUpdate(request), "title");
    }

    @Test
    void updateRejectsDescriptionTooLong() {
        var request = new TaskUpdateRequest("updated title", "x".repeat(2001), 1, 0, LocalDate.of(2027, 1, 1), true);
        assertInvalid(() -> validator.validateUpdate(request), "description");
    }

    @Test
    void updateRejectsPriorityBelowMinimum() {
        var request = new TaskUpdateRequest("updated title", "updated description", 0, 0, LocalDate.of(2027, 1, 1), true);
        assertInvalid(() -> validator.validateUpdate(request), "priority");
    }

    @Test
    void updateRejectsPriorityAboveMaximum() {
        var request = new TaskUpdateRequest("updated title", "updated description", 6, 0, LocalDate.of(2027, 1, 1), true);
        assertInvalid(() -> validator.validateUpdate(request), "priority");
    }

    @Test
    void updateRejectsEstimatedHoursBelowMinimum() {
        var request = new TaskUpdateRequest("updated title", "updated description", 1, -1, LocalDate.of(2027, 1, 1), true);
        assertInvalid(() -> validator.validateUpdate(request), "estimatedHours");
    }

    @Test
    void updateRejectsEstimatedHoursAboveMaximum() {
        var request = new TaskUpdateRequest("updated title", "updated description", 1, 501, LocalDate.of(2027, 1, 1), true);
        assertInvalid(() -> validator.validateUpdate(request), "estimatedHours");
    }

    private static void assertInvalid(ThrowingCallable call, String field) {
        assertThatThrownBy(call).isInstanceOfSatisfying(ValidationException.class,
                e -> assertThat(e.errors()).extracting(FieldError::field).contains(field));
    }

}
