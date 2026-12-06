package com.baeldung.sample.notification;



import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;

import com.baeldung.sample.common.FieldError;
import com.baeldung.sample.common.ValidationException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class NotificationValidatorTest {

    private final NotificationValidator validator = new NotificationValidator();

    @Test
    void acceptsValidRequests() {
        assertThatCode(() -> validator.validateCreate(NotificationFixtures.validCreateRequest(1))).doesNotThrowAnyException();
        assertThatCode(() -> validator.validateCreate(NotificationFixtures.requiredOnlyCreateRequest(1))).doesNotThrowAnyException();
        assertThatCode(() -> validator.validateUpdate(NotificationFixtures.fullUpdateRequest())).doesNotThrowAnyException();
        assertThatCode(() -> validator.validateUpdate(NotificationFixtures.emptyUpdateRequest())).doesNotThrowAnyException();
    }

    @Test
    void createRejectsRecipientNull() {
        int i = 1;
        var request = new NotificationCreateRequest(null, "subject " + i, "body " + i, 0 + (i % 11), i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "recipient");
    }

    @Test
    void createRejectsRecipientBlank() {
        int i = 1;
        var request = new NotificationCreateRequest("   ", "subject " + i, "body " + i, 0 + (i % 11), i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "recipient");
    }

    @Test
    void createRejectsRecipientTooLong() {
        int i = 1;
        var request = new NotificationCreateRequest("x".repeat(121), "subject " + i, "body " + i, 0 + (i % 11), i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "recipient");
    }

    @Test
    void createRejectsRecipientInvalidEmail() {
        int i = 1;
        var request = new NotificationCreateRequest("not-an-email", "subject " + i, "body " + i, 0 + (i % 11), i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "recipient");
    }

    @Test
    void createRejectsSubjectNull() {
        int i = 1;
        var request = new NotificationCreateRequest("user" + i + "@example.com", null, "body " + i, 0 + (i % 11), i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "subject");
    }

    @Test
    void createRejectsSubjectBlank() {
        int i = 1;
        var request = new NotificationCreateRequest("user" + i + "@example.com", "   ", "body " + i, 0 + (i % 11), i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "subject");
    }

    @Test
    void createRejectsSubjectTooLong() {
        int i = 1;
        var request = new NotificationCreateRequest("user" + i + "@example.com", "x".repeat(151), "body " + i, 0 + (i % 11), i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "subject");
    }

    @Test
    void createRejectsBodyTooLong() {
        int i = 1;
        var request = new NotificationCreateRequest("user" + i + "@example.com", "subject " + i, "x".repeat(5001), 0 + (i % 11), i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "body");
    }

    @Test
    void createRejectsRetriesBelowMinimum() {
        int i = 1;
        var request = new NotificationCreateRequest("user" + i + "@example.com", "subject " + i, "body " + i, -1, i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "retries");
    }

    @Test
    void createRejectsRetriesAboveMaximum() {
        int i = 1;
        var request = new NotificationCreateRequest("user" + i + "@example.com", "subject " + i, "body " + i, 11, i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "retries");
    }

    @Test
    void updateRejectsRecipientBlank() {
        var request = new NotificationUpdateRequest("   ", "updated subject", "updated body", 0, true);
        assertInvalid(() -> validator.validateUpdate(request), "recipient");
    }

    @Test
    void updateRejectsRecipientTooLong() {
        var request = new NotificationUpdateRequest("x".repeat(121), "updated subject", "updated body", 0, true);
        assertInvalid(() -> validator.validateUpdate(request), "recipient");
    }

    @Test
    void updateRejectsRecipientInvalidEmail() {
        var request = new NotificationUpdateRequest("not-an-email", "updated subject", "updated body", 0, true);
        assertInvalid(() -> validator.validateUpdate(request), "recipient");
    }

    @Test
    void updateRejectsSubjectBlank() {
        var request = new NotificationUpdateRequest("updated@example.com", "   ", "updated body", 0, true);
        assertInvalid(() -> validator.validateUpdate(request), "subject");
    }

    @Test
    void updateRejectsSubjectTooLong() {
        var request = new NotificationUpdateRequest("updated@example.com", "x".repeat(151), "updated body", 0, true);
        assertInvalid(() -> validator.validateUpdate(request), "subject");
    }

    @Test
    void updateRejectsBodyTooLong() {
        var request = new NotificationUpdateRequest("updated@example.com", "updated subject", "x".repeat(5001), 0, true);
        assertInvalid(() -> validator.validateUpdate(request), "body");
    }

    @Test
    void updateRejectsRetriesBelowMinimum() {
        var request = new NotificationUpdateRequest("updated@example.com", "updated subject", "updated body", -1, true);
        assertInvalid(() -> validator.validateUpdate(request), "retries");
    }

    @Test
    void updateRejectsRetriesAboveMaximum() {
        var request = new NotificationUpdateRequest("updated@example.com", "updated subject", "updated body", 11, true);
        assertInvalid(() -> validator.validateUpdate(request), "retries");
    }

    private static void assertInvalid(ThrowingCallable call, String field) {
        assertThatThrownBy(call).isInstanceOfSatisfying(ValidationException.class,
                e -> assertThat(e.errors()).extracting(FieldError::field).contains(field));
    }

}
