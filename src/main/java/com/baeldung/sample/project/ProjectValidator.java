package com.baeldung.sample.project;

import org.springframework.stereotype.Component;

import com.baeldung.sample.common.Validator;

@Component
public class ProjectValidator {

    public void validateCreate(ProjectCreateRequest request) {
        Validator.create()
                .notBlank("name", request.name())
                .maxLength("name", request.name(), 80)
                .maxLength("description", request.description(), 2000)
                .notNull("budget", request.budget())
                .min("budget", request.budget(), 0)
                .notNull("startDate", request.startDate())
                .notBefore("endDate", request.endDate(), request.startDate())
                .throwIfInvalid();
    }

    public void validateUpdate(ProjectUpdateRequest request) {
        Validator.create()
                .notBlankIfPresent("name", request.name())
                .maxLength("name", request.name(), 80)
                .maxLength("description", request.description(), 2000)
                .min("budget", request.budget(), 0)
                .throwIfInvalid();
    }

}
