package com.baeldung.sample.member;



import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;

import com.baeldung.sample.common.FieldError;
import com.baeldung.sample.common.ValidationException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MemberValidatorTest {

    private final MemberValidator validator = new MemberValidator();

    @Test
    void acceptsValidRequests() {
        assertThatCode(() -> validator.validateCreate(MemberFixtures.validCreateRequest(1))).doesNotThrowAnyException();
        assertThatCode(() -> validator.validateCreate(MemberFixtures.requiredOnlyCreateRequest(1))).doesNotThrowAnyException();
        assertThatCode(() -> validator.validateUpdate(MemberFixtures.fullUpdateRequest())).doesNotThrowAnyException();
        assertThatCode(() -> validator.validateUpdate(MemberFixtures.emptyUpdateRequest())).doesNotThrowAnyException();
    }

    @Test
    void createRejectsFirstNameNull() {
        int i = 1;
        var request = new MemberCreateRequest(null, "lastName " + i, "user" + i + "@example.com", "phone " + i, 0 + (i % 41), i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "firstName");
    }

    @Test
    void createRejectsFirstNameBlank() {
        int i = 1;
        var request = new MemberCreateRequest("   ", "lastName " + i, "user" + i + "@example.com", "phone " + i, 0 + (i % 41), i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "firstName");
    }

    @Test
    void createRejectsFirstNameTooLong() {
        int i = 1;
        var request = new MemberCreateRequest("x".repeat(51), "lastName " + i, "user" + i + "@example.com", "phone " + i, 0 + (i % 41), i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "firstName");
    }

    @Test
    void createRejectsLastNameNull() {
        int i = 1;
        var request = new MemberCreateRequest("firstName " + i, null, "user" + i + "@example.com", "phone " + i, 0 + (i % 41), i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "lastName");
    }

    @Test
    void createRejectsLastNameBlank() {
        int i = 1;
        var request = new MemberCreateRequest("firstName " + i, "   ", "user" + i + "@example.com", "phone " + i, 0 + (i % 41), i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "lastName");
    }

    @Test
    void createRejectsLastNameTooLong() {
        int i = 1;
        var request = new MemberCreateRequest("firstName " + i, "x".repeat(51), "user" + i + "@example.com", "phone " + i, 0 + (i % 41), i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "lastName");
    }

    @Test
    void createRejectsEmailNull() {
        int i = 1;
        var request = new MemberCreateRequest("firstName " + i, "lastName " + i, null, "phone " + i, 0 + (i % 41), i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "email");
    }

    @Test
    void createRejectsEmailBlank() {
        int i = 1;
        var request = new MemberCreateRequest("firstName " + i, "lastName " + i, "   ", "phone " + i, 0 + (i % 41), i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "email");
    }

    @Test
    void createRejectsEmailTooLong() {
        int i = 1;
        var request = new MemberCreateRequest("firstName " + i, "lastName " + i, "x".repeat(121), "phone " + i, 0 + (i % 41), i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "email");
    }

    @Test
    void createRejectsEmailInvalidEmail() {
        int i = 1;
        var request = new MemberCreateRequest("firstName " + i, "lastName " + i, "not-an-email", "phone " + i, 0 + (i % 41), i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "email");
    }

    @Test
    void createRejectsPhoneTooLong() {
        int i = 1;
        var request = new MemberCreateRequest("firstName " + i, "lastName " + i, "user" + i + "@example.com", "x".repeat(21), 0 + (i % 41), i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "phone");
    }

    @Test
    void createRejectsSeniorityBelowMinimum() {
        int i = 1;
        var request = new MemberCreateRequest("firstName " + i, "lastName " + i, "user" + i + "@example.com", "phone " + i, -1, i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "seniority");
    }

    @Test
    void createRejectsSeniorityAboveMaximum() {
        int i = 1;
        var request = new MemberCreateRequest("firstName " + i, "lastName " + i, "user" + i + "@example.com", "phone " + i, 41, i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "seniority");
    }

    @Test
    void updateRejectsFirstNameBlank() {
        var request = new MemberUpdateRequest("   ", "updated lastName", "updated@example.com", "updated phone", 0, true);
        assertInvalid(() -> validator.validateUpdate(request), "firstName");
    }

    @Test
    void updateRejectsFirstNameTooLong() {
        var request = new MemberUpdateRequest("x".repeat(51), "updated lastName", "updated@example.com", "updated phone", 0, true);
        assertInvalid(() -> validator.validateUpdate(request), "firstName");
    }

    @Test
    void updateRejectsLastNameBlank() {
        var request = new MemberUpdateRequest("updated firstName", "   ", "updated@example.com", "updated phone", 0, true);
        assertInvalid(() -> validator.validateUpdate(request), "lastName");
    }

    @Test
    void updateRejectsLastNameTooLong() {
        var request = new MemberUpdateRequest("updated firstName", "x".repeat(51), "updated@example.com", "updated phone", 0, true);
        assertInvalid(() -> validator.validateUpdate(request), "lastName");
    }

    @Test
    void updateRejectsEmailBlank() {
        var request = new MemberUpdateRequest("updated firstName", "updated lastName", "   ", "updated phone", 0, true);
        assertInvalid(() -> validator.validateUpdate(request), "email");
    }

    @Test
    void updateRejectsEmailTooLong() {
        var request = new MemberUpdateRequest("updated firstName", "updated lastName", "x".repeat(121), "updated phone", 0, true);
        assertInvalid(() -> validator.validateUpdate(request), "email");
    }

    @Test
    void updateRejectsEmailInvalidEmail() {
        var request = new MemberUpdateRequest("updated firstName", "updated lastName", "not-an-email", "updated phone", 0, true);
        assertInvalid(() -> validator.validateUpdate(request), "email");
    }

    @Test
    void updateRejectsPhoneTooLong() {
        var request = new MemberUpdateRequest("updated firstName", "updated lastName", "updated@example.com", "x".repeat(21), 0, true);
        assertInvalid(() -> validator.validateUpdate(request), "phone");
    }

    @Test
    void updateRejectsSeniorityBelowMinimum() {
        var request = new MemberUpdateRequest("updated firstName", "updated lastName", "updated@example.com", "updated phone", -1, true);
        assertInvalid(() -> validator.validateUpdate(request), "seniority");
    }

    @Test
    void updateRejectsSeniorityAboveMaximum() {
        var request = new MemberUpdateRequest("updated firstName", "updated lastName", "updated@example.com", "updated phone", 41, true);
        assertInvalid(() -> validator.validateUpdate(request), "seniority");
    }

    private static void assertInvalid(ThrowingCallable call, String field) {
        assertThatThrownBy(call).isInstanceOfSatisfying(ValidationException.class,
                e -> assertThat(e.errors()).extracting(FieldError::field).contains(field));
    }

}
