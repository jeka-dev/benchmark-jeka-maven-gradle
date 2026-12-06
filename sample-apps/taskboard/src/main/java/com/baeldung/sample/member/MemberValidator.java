package com.baeldung.sample.member;

import org.springframework.stereotype.Component;

import com.baeldung.sample.common.Validator;

@Component
public class MemberValidator {

    public void validateCreate(MemberCreateRequest request) {
        Validator.create()
                .notBlank("firstName", request.firstName())
                .maxLength("firstName", request.firstName(), 50)
                .notBlank("lastName", request.lastName())
                .maxLength("lastName", request.lastName(), 50)
                .notBlank("email", request.email())
                .maxLength("email", request.email(), 120)
                .email("email", request.email())
                .maxLength("phone", request.phone(), 20)
                .min("seniority", request.seniority(), 0)
                .max("seniority", request.seniority(), 40)
                .throwIfInvalid();
    }

    public void validateUpdate(MemberUpdateRequest request) {
        Validator.create()
                .notBlankIfPresent("firstName", request.firstName())
                .maxLength("firstName", request.firstName(), 50)
                .notBlankIfPresent("lastName", request.lastName())
                .maxLength("lastName", request.lastName(), 50)
                .notBlankIfPresent("email", request.email())
                .maxLength("email", request.email(), 120)
                .email("email", request.email())
                .maxLength("phone", request.phone(), 20)
                .min("seniority", request.seniority(), 0)
                .max("seniority", request.seniority(), 40)
                .throwIfInvalid();
    }

}
