package com.baeldung.sample.attachment;

import org.springframework.stereotype.Component;

import com.baeldung.sample.common.Validator;

@Component
public class AttachmentValidator {

    public void validateCreate(AttachmentCreateRequest request) {
        Validator.create()
                .notBlank("fileName", request.fileName())
                .maxLength("fileName", request.fileName(), 255)
                .notBlank("contentType", request.contentType())
                .maxLength("contentType", request.contentType(), 100)
                .notNull("sizeBytes", request.sizeBytes())
                .min("sizeBytes", request.sizeBytes(), 0)
                .max("sizeBytes", request.sizeBytes(), 104857600)
                .maxLength("checksum", request.checksum(), 64)
                .throwIfInvalid();
    }

    public void validateUpdate(AttachmentUpdateRequest request) {
        Validator.create()
                .notBlankIfPresent("fileName", request.fileName())
                .maxLength("fileName", request.fileName(), 255)
                .notBlankIfPresent("contentType", request.contentType())
                .maxLength("contentType", request.contentType(), 100)
                .min("sizeBytes", request.sizeBytes(), 0)
                .max("sizeBytes", request.sizeBytes(), 104857600)
                .maxLength("checksum", request.checksum(), 64)
                .throwIfInvalid();
    }

}
