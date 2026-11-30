package com.baeldung.sample.notification;

import org.springframework.stereotype.Component;

import com.baeldung.sample.common.Validator;

@Component
public class NotificationValidator {

    public void validateCreate(NotificationCreateRequest request) {
        Validator.create()
                .notBlank("recipient", request.recipient())
                .maxLength("recipient", request.recipient(), 120)
                .email("recipient", request.recipient())
                .notBlank("subject", request.subject())
                .maxLength("subject", request.subject(), 150)
                .maxLength("body", request.body(), 5000)
                .min("retries", request.retries(), 0)
                .max("retries", request.retries(), 10)
                .throwIfInvalid();
    }

    public void validateUpdate(NotificationUpdateRequest request) {
        Validator.create()
                .notBlankIfPresent("recipient", request.recipient())
                .maxLength("recipient", request.recipient(), 120)
                .email("recipient", request.recipient())
                .notBlankIfPresent("subject", request.subject())
                .maxLength("subject", request.subject(), 150)
                .maxLength("body", request.body(), 5000)
                .min("retries", request.retries(), 0)
                .max("retries", request.retries(), 10)
                .throwIfInvalid();
    }

}
