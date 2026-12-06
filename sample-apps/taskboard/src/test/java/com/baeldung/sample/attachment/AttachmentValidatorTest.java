package com.baeldung.sample.attachment;



import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;

import com.baeldung.sample.common.FieldError;
import com.baeldung.sample.common.ValidationException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AttachmentValidatorTest {

    private final AttachmentValidator validator = new AttachmentValidator();

    @Test
    void acceptsValidRequests() {
        assertThatCode(() -> validator.validateCreate(AttachmentFixtures.validCreateRequest(1))).doesNotThrowAnyException();
        assertThatCode(() -> validator.validateCreate(AttachmentFixtures.requiredOnlyCreateRequest(1))).doesNotThrowAnyException();
        assertThatCode(() -> validator.validateUpdate(AttachmentFixtures.fullUpdateRequest())).doesNotThrowAnyException();
        assertThatCode(() -> validator.validateUpdate(AttachmentFixtures.emptyUpdateRequest())).doesNotThrowAnyException();
    }

    @Test
    void createRejectsFileNameNull() {
        int i = 1;
        var request = new AttachmentCreateRequest(null, "contentType " + i, (long) (0 + (i % 104857601)), "checksum " + i, i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "fileName");
    }

    @Test
    void createRejectsFileNameBlank() {
        int i = 1;
        var request = new AttachmentCreateRequest("   ", "contentType " + i, (long) (0 + (i % 104857601)), "checksum " + i, i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "fileName");
    }

    @Test
    void createRejectsFileNameTooLong() {
        int i = 1;
        var request = new AttachmentCreateRequest("x".repeat(256), "contentType " + i, (long) (0 + (i % 104857601)), "checksum " + i, i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "fileName");
    }

    @Test
    void createRejectsContentTypeNull() {
        int i = 1;
        var request = new AttachmentCreateRequest("fileName " + i, null, (long) (0 + (i % 104857601)), "checksum " + i, i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "contentType");
    }

    @Test
    void createRejectsContentTypeBlank() {
        int i = 1;
        var request = new AttachmentCreateRequest("fileName " + i, "   ", (long) (0 + (i % 104857601)), "checksum " + i, i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "contentType");
    }

    @Test
    void createRejectsContentTypeTooLong() {
        int i = 1;
        var request = new AttachmentCreateRequest("fileName " + i, "x".repeat(101), (long) (0 + (i % 104857601)), "checksum " + i, i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "contentType");
    }

    @Test
    void createRejectsSizeBytesNull() {
        int i = 1;
        var request = new AttachmentCreateRequest("fileName " + i, "contentType " + i, null, "checksum " + i, i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "sizeBytes");
    }

    @Test
    void createRejectsSizeBytesBelowMinimum() {
        int i = 1;
        var request = new AttachmentCreateRequest("fileName " + i, "contentType " + i, -1L, "checksum " + i, i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "sizeBytes");
    }

    @Test
    void createRejectsSizeBytesAboveMaximum() {
        int i = 1;
        var request = new AttachmentCreateRequest("fileName " + i, "contentType " + i, 104857601L, "checksum " + i, i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "sizeBytes");
    }

    @Test
    void createRejectsChecksumTooLong() {
        int i = 1;
        var request = new AttachmentCreateRequest("fileName " + i, "contentType " + i, (long) (0 + (i % 104857601)), "x".repeat(65), i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "checksum");
    }

    @Test
    void updateRejectsFileNameBlank() {
        var request = new AttachmentUpdateRequest("   ", "updated contentType", 0L, "updated checksum", true);
        assertInvalid(() -> validator.validateUpdate(request), "fileName");
    }

    @Test
    void updateRejectsFileNameTooLong() {
        var request = new AttachmentUpdateRequest("x".repeat(256), "updated contentType", 0L, "updated checksum", true);
        assertInvalid(() -> validator.validateUpdate(request), "fileName");
    }

    @Test
    void updateRejectsContentTypeBlank() {
        var request = new AttachmentUpdateRequest("updated fileName", "   ", 0L, "updated checksum", true);
        assertInvalid(() -> validator.validateUpdate(request), "contentType");
    }

    @Test
    void updateRejectsContentTypeTooLong() {
        var request = new AttachmentUpdateRequest("updated fileName", "x".repeat(101), 0L, "updated checksum", true);
        assertInvalid(() -> validator.validateUpdate(request), "contentType");
    }

    @Test
    void updateRejectsSizeBytesBelowMinimum() {
        var request = new AttachmentUpdateRequest("updated fileName", "updated contentType", -1L, "updated checksum", true);
        assertInvalid(() -> validator.validateUpdate(request), "sizeBytes");
    }

    @Test
    void updateRejectsSizeBytesAboveMaximum() {
        var request = new AttachmentUpdateRequest("updated fileName", "updated contentType", 104857601L, "updated checksum", true);
        assertInvalid(() -> validator.validateUpdate(request), "sizeBytes");
    }

    @Test
    void updateRejectsChecksumTooLong() {
        var request = new AttachmentUpdateRequest("updated fileName", "updated contentType", 0L, "x".repeat(65), true);
        assertInvalid(() -> validator.validateUpdate(request), "checksum");
    }

    private static void assertInvalid(ThrowingCallable call, String field) {
        assertThatThrownBy(call).isInstanceOfSatisfying(ValidationException.class,
                e -> assertThat(e.errors()).extracting(FieldError::field).contains(field));
    }

}
