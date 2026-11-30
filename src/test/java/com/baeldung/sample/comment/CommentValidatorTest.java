package com.baeldung.sample.comment;



import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;

import com.baeldung.sample.common.FieldError;
import com.baeldung.sample.common.ValidationException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CommentValidatorTest {

    private final CommentValidator validator = new CommentValidator();

    @Test
    void acceptsValidRequests() {
        assertThatCode(() -> validator.validateCreate(CommentFixtures.validCreateRequest(1))).doesNotThrowAnyException();
        assertThatCode(() -> validator.validateCreate(CommentFixtures.requiredOnlyCreateRequest(1))).doesNotThrowAnyException();
        assertThatCode(() -> validator.validateUpdate(CommentFixtures.fullUpdateRequest())).doesNotThrowAnyException();
        assertThatCode(() -> validator.validateUpdate(CommentFixtures.emptyUpdateRequest())).doesNotThrowAnyException();
    }

    @Test
    void createRejectsAuthorNull() {
        int i = 1;
        var request = new CommentCreateRequest(null, "content " + i, 0 + i, i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "author");
    }

    @Test
    void createRejectsAuthorBlank() {
        int i = 1;
        var request = new CommentCreateRequest("   ", "content " + i, 0 + i, i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "author");
    }

    @Test
    void createRejectsAuthorTooLong() {
        int i = 1;
        var request = new CommentCreateRequest("x".repeat(81), "content " + i, 0 + i, i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "author");
    }

    @Test
    void createRejectsContentNull() {
        int i = 1;
        var request = new CommentCreateRequest("author " + i, null, 0 + i, i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "content");
    }

    @Test
    void createRejectsContentBlank() {
        int i = 1;
        var request = new CommentCreateRequest("author " + i, "   ", 0 + i, i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "content");
    }

    @Test
    void createRejectsContentTooLong() {
        int i = 1;
        var request = new CommentCreateRequest("author " + i, "x".repeat(4001), 0 + i, i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "content");
    }

    @Test
    void createRejectsLikesBelowMinimum() {
        int i = 1;
        var request = new CommentCreateRequest("author " + i, "content " + i, -1, i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "likes");
    }

    @Test
    void updateRejectsAuthorBlank() {
        var request = new CommentUpdateRequest("   ", "updated content", 0, true);
        assertInvalid(() -> validator.validateUpdate(request), "author");
    }

    @Test
    void updateRejectsAuthorTooLong() {
        var request = new CommentUpdateRequest("x".repeat(81), "updated content", 0, true);
        assertInvalid(() -> validator.validateUpdate(request), "author");
    }

    @Test
    void updateRejectsContentBlank() {
        var request = new CommentUpdateRequest("updated author", "   ", 0, true);
        assertInvalid(() -> validator.validateUpdate(request), "content");
    }

    @Test
    void updateRejectsContentTooLong() {
        var request = new CommentUpdateRequest("updated author", "x".repeat(4001), 0, true);
        assertInvalid(() -> validator.validateUpdate(request), "content");
    }

    @Test
    void updateRejectsLikesBelowMinimum() {
        var request = new CommentUpdateRequest("updated author", "updated content", -1, true);
        assertInvalid(() -> validator.validateUpdate(request), "likes");
    }

    private static void assertInvalid(ThrowingCallable call, String field) {
        assertThatThrownBy(call).isInstanceOfSatisfying(ValidationException.class,
                e -> assertThat(e.errors()).extracting(FieldError::field).contains(field));
    }

}
