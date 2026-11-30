package com.baeldung.sample.common;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;
import org.springframework.graphql.execution.ErrorType;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;

class ErrorHandlingTest {

    private static final Instant NOW = Instant.parse("2026-01-15T10:00:00Z");

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler(Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void notFoundIsMappedTo404() {
        NotFoundException exception = new NotFoundException("Task", 7L);
        ResponseEntity<ApiError> response = handler.handleNotFound(exception);
        assertThat(response.getStatusCode().value()).isEqualTo(404);
        assertThat(response.getBody()).isEqualTo(new ApiError(404, "Not Found", "Task 7 not found", java.util.List.of(), NOW));
        assertThat(exception.resource()).isEqualTo("Task");
        assertThat(exception.id()).isEqualTo(7L);
    }

    @Test
    void validationIsMappedTo400WithDetails() {
        ResponseEntity<ApiError> response = handler.handleValidation(new ValidationException("name", "must not be blank"));
        assertThat(response.getStatusCode().value()).isEqualTo(400);
        assertThat(response.getBody().details()).containsExactly(new FieldError("name", "must not be blank"));
    }

    @Test
    void conflictIsMappedTo409() {
        ResponseEntity<ApiError> response = handler.handleConflict(new ConflictException("already exists"));
        assertThat(response.getStatusCode().value()).isEqualTo(409);
        assertThat(response.getBody().message()).isEqualTo("already exists");
    }

    @Test
    void graphQlErrorsAreClassified() {
        assertThat(GraphQlExceptionResolver.classify(new NotFoundException("Task", 1L))).isEqualTo(ErrorType.NOT_FOUND);
        assertThat(GraphQlExceptionResolver.classify(new ValidationException("a", "b"))).isEqualTo(ErrorType.BAD_REQUEST);
        assertThat(GraphQlExceptionResolver.classify(new ConflictException("c"))).isEqualTo(ErrorType.BAD_REQUEST);
        assertThat(GraphQlExceptionResolver.classify(new IllegalStateException())).isNull();
        assertThat(new GraphQlExceptionResolver().resolveToSingleError(new IllegalStateException(), null)).isNull();
    }

    @Test
    void clockConfigurationUsesUtc() {
        assertThat(new ClockConfiguration().clock().getZone()).isEqualTo(ZoneOffset.UTC);
    }

}
