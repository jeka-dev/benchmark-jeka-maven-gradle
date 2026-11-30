package com.baeldung.sample.tag;

import org.springframework.stereotype.Component;

import com.baeldung.sample.common.Validator;

@Component
public class TagValidator {

    public void validateCreate(TagCreateRequest request) {
        Validator.create()
                .notBlank("label", request.label())
                .maxLength("label", request.label(), 40)
                .notBlank("color", request.color())
                .maxLength("color", request.color(), 7)
                .min("usageCount", request.usageCount(), 0)
                .throwIfInvalid();
    }

    public void validateUpdate(TagUpdateRequest request) {
        Validator.create()
                .notBlankIfPresent("label", request.label())
                .maxLength("label", request.label(), 40)
                .notBlankIfPresent("color", request.color())
                .maxLength("color", request.color(), 7)
                .min("usageCount", request.usageCount(), 0)
                .throwIfInvalid();
    }

}
