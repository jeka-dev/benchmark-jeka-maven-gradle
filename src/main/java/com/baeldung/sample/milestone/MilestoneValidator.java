package com.baeldung.sample.milestone;

import org.springframework.stereotype.Component;

import com.baeldung.sample.common.Validator;

@Component
public class MilestoneValidator {

    public void validateCreate(MilestoneCreateRequest request) {
        Validator.create()
                .notBlank("title", request.title())
                .maxLength("title", request.title(), 120)
                .maxLength("description", request.description(), 2000)
                .notNull("targetDate", request.targetDate())
                .min("progress", request.progress(), 0)
                .max("progress", request.progress(), 100)
                .throwIfInvalid();
    }

    public void validateUpdate(MilestoneUpdateRequest request) {
        Validator.create()
                .notBlankIfPresent("title", request.title())
                .maxLength("title", request.title(), 120)
                .maxLength("description", request.description(), 2000)
                .min("progress", request.progress(), 0)
                .max("progress", request.progress(), 100)
                .throwIfInvalid();
    }

}
