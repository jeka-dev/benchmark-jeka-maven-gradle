package com.baeldung.sample.project;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;

import com.baeldung.sample.common.FieldError;
import com.baeldung.sample.common.ValidationException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ProjectValidatorTest {

    private final ProjectValidator validator = new ProjectValidator();

    @Test
    void acceptsValidRequests() {
        assertThatCode(() -> validator.validateCreate(ProjectFixtures.validCreateRequest(1))).doesNotThrowAnyException();
        assertThatCode(() -> validator.validateCreate(ProjectFixtures.requiredOnlyCreateRequest(1))).doesNotThrowAnyException();
        assertThatCode(() -> validator.validateUpdate(ProjectFixtures.fullUpdateRequest())).doesNotThrowAnyException();
        assertThatCode(() -> validator.validateUpdate(ProjectFixtures.emptyUpdateRequest())).doesNotThrowAnyException();
    }

    @Test
    void createRejectsNameNull() {
        int i = 1;
        var request = new ProjectCreateRequest(null, "description " + i, new BigDecimal(i * 10 + ".50"), LocalDate.of(2026, 3, 1).plusDays(i), LocalDate.of(2026, 3, 1).plusDays(i), i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "name");
    }

    @Test
    void createRejectsNameBlank() {
        int i = 1;
        var request = new ProjectCreateRequest("   ", "description " + i, new BigDecimal(i * 10 + ".50"), LocalDate.of(2026, 3, 1).plusDays(i), LocalDate.of(2026, 3, 1).plusDays(i), i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "name");
    }

    @Test
    void createRejectsNameTooLong() {
        int i = 1;
        var request = new ProjectCreateRequest("x".repeat(81), "description " + i, new BigDecimal(i * 10 + ".50"), LocalDate.of(2026, 3, 1).plusDays(i), LocalDate.of(2026, 3, 1).plusDays(i), i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "name");
    }

    @Test
    void createRejectsDescriptionTooLong() {
        int i = 1;
        var request = new ProjectCreateRequest("name " + i, "x".repeat(2001), new BigDecimal(i * 10 + ".50"), LocalDate.of(2026, 3, 1).plusDays(i), LocalDate.of(2026, 3, 1).plusDays(i), i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "description");
    }

    @Test
    void createRejectsBudgetNull() {
        int i = 1;
        var request = new ProjectCreateRequest("name " + i, "description " + i, null, LocalDate.of(2026, 3, 1).plusDays(i), LocalDate.of(2026, 3, 1).plusDays(i), i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "budget");
    }

    @Test
    void createRejectsBudgetBelowMinimum() {
        int i = 1;
        var request = new ProjectCreateRequest("name " + i, "description " + i, new BigDecimal("-1"), LocalDate.of(2026, 3, 1).plusDays(i), LocalDate.of(2026, 3, 1).plusDays(i), i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "budget");
    }

    @Test
    void createRejectsStartDateNull() {
        int i = 1;
        var request = new ProjectCreateRequest("name " + i, "description " + i, new BigDecimal(i * 10 + ".50"), null, LocalDate.of(2026, 3, 1).plusDays(i), i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "startDate");
    }

    @Test
    void createRejectsEndDateBeforeStartDate() {
        int i = 1;
        var request = new ProjectCreateRequest("name " + i, "description " + i, new BigDecimal(i * 10 + ".50"), LocalDate.of(2026, 3, 1).plusDays(i), LocalDate.of(2020, 1, 1), i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "endDate");
    }

    @Test
    void updateRejectsNameBlank() {
        var request = new ProjectUpdateRequest("   ", "updated description", new BigDecimal("99.99"), LocalDate.of(2027, 1, 1), LocalDate.of(2027, 1, 1), true);
        assertInvalid(() -> validator.validateUpdate(request), "name");
    }

    @Test
    void updateRejectsNameTooLong() {
        var request = new ProjectUpdateRequest("x".repeat(81), "updated description", new BigDecimal("99.99"), LocalDate.of(2027, 1, 1), LocalDate.of(2027, 1, 1), true);
        assertInvalid(() -> validator.validateUpdate(request), "name");
    }

    @Test
    void updateRejectsDescriptionTooLong() {
        var request = new ProjectUpdateRequest("updated name", "x".repeat(2001), new BigDecimal("99.99"), LocalDate.of(2027, 1, 1), LocalDate.of(2027, 1, 1), true);
        assertInvalid(() -> validator.validateUpdate(request), "description");
    }

    @Test
    void updateRejectsBudgetBelowMinimum() {
        var request = new ProjectUpdateRequest("updated name", "updated description", new BigDecimal("-1"), LocalDate.of(2027, 1, 1), LocalDate.of(2027, 1, 1), true);
        assertInvalid(() -> validator.validateUpdate(request), "budget");
    }

    private static void assertInvalid(ThrowingCallable call, String field) {
        assertThatThrownBy(call).isInstanceOfSatisfying(ValidationException.class,
                e -> assertThat(e.errors()).extracting(FieldError::field).contains(field));
    }

}
