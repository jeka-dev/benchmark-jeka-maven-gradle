package com.baeldung.sample.team;

import org.springframework.stereotype.Component;

import com.baeldung.sample.common.Validator;

@Component
public class TeamValidator {

    public void validateCreate(TeamCreateRequest request) {
        Validator.create()
                .notBlank("name", request.name())
                .maxLength("name", request.name(), 60)
                .maxLength("description", request.description(), 500)
                .notNull("maxMembers", request.maxMembers())
                .min("maxMembers", request.maxMembers(), 1)
                .max("maxMembers", request.maxMembers(), 50)
                .throwIfInvalid();
    }

    public void validateUpdate(TeamUpdateRequest request) {
        Validator.create()
                .notBlankIfPresent("name", request.name())
                .maxLength("name", request.name(), 60)
                .maxLength("description", request.description(), 500)
                .min("maxMembers", request.maxMembers(), 1)
                .max("maxMembers", request.maxMembers(), 50)
                .throwIfInvalid();
    }

}
