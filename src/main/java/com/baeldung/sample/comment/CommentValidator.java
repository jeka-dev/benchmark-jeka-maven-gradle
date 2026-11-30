package com.baeldung.sample.comment;

import org.springframework.stereotype.Component;

import com.baeldung.sample.common.Validator;

@Component
public class CommentValidator {

    public void validateCreate(CommentCreateRequest request) {
        Validator.create()
                .notBlank("author", request.author())
                .maxLength("author", request.author(), 80)
                .notBlank("content", request.content())
                .maxLength("content", request.content(), 4000)
                .min("likes", request.likes(), 0)
                .throwIfInvalid();
    }

    public void validateUpdate(CommentUpdateRequest request) {
        Validator.create()
                .notBlankIfPresent("author", request.author())
                .maxLength("author", request.author(), 80)
                .notBlankIfPresent("content", request.content())
                .maxLength("content", request.content(), 4000)
                .min("likes", request.likes(), 0)
                .throwIfInvalid();
    }

}
