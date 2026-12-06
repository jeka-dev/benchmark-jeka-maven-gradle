package com.baeldung.sample.task;

import org.springframework.stereotype.Component;

import com.baeldung.sample.common.Validator;

@Component
public class TaskValidator {

    public void validateCreate(TaskCreateRequest request) {
        Validator.create()
                .notBlank("title", request.title())
                .maxLength("title", request.title(), 120)
                .maxLength("description", request.description(), 2000)
                .notNull("priority", request.priority())
                .min("priority", request.priority(), 1)
                .max("priority", request.priority(), 5)
                .min("estimatedHours", request.estimatedHours(), 0)
                .max("estimatedHours", request.estimatedHours(), 500)
                .throwIfInvalid();
    }

    public void validateUpdate(TaskUpdateRequest request) {
        Validator.create()
                .notBlankIfPresent("title", request.title())
                .maxLength("title", request.title(), 120)
                .maxLength("description", request.description(), 2000)
                .min("priority", request.priority(), 1)
                .max("priority", request.priority(), 5)
                .min("estimatedHours", request.estimatedHours(), 0)
                .max("estimatedHours", request.estimatedHours(), 500)
                .throwIfInvalid();
    }

}
