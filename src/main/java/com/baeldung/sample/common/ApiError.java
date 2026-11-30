package com.baeldung.sample.common;

import java.time.Instant;
import java.util.List;

public record ApiError(int status, String error, String message, List<FieldError> details, Instant timestamp) {
}
