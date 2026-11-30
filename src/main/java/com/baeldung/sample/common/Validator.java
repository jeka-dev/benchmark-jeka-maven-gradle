package com.baeldung.sample.common;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Fluent collector of field errors.
 */
public final class Validator {

    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final List<FieldError> errors = new ArrayList<>();

    private Validator() {
    }

    public static Validator create() {
        return new Validator();
    }

    public Validator notNull(String field, Object value) {
        return check(value != null, field, "must not be null");
    }

    public Validator notBlank(String field, String value) {
        return check(!Strings.isBlank(value), field, "must not be blank");
    }

    public Validator notBlankIfPresent(String field, String value) {
        return check(value == null || !value.isBlank(), field, "must not be blank");
    }

    public Validator maxLength(String field, String value, int max) {
        return check(value == null || value.length() <= max, field, "must be at most " + max + " characters long");
    }

    public Validator email(String field, String value) {
        return check(value == null || EMAIL.matcher(value).matches(), field, "must be a valid email address");
    }

    public Validator min(String field, Number value, long min) {
        return check(value == null || toBigDecimal(value).compareTo(BigDecimal.valueOf(min)) >= 0,
                field, "must be greater than or equal to " + min);
    }

    public Validator max(String field, Number value, long max) {
        return check(value == null || toBigDecimal(value).compareTo(BigDecimal.valueOf(max)) <= 0,
                field, "must be less than or equal to " + max);
    }

    public Validator notBefore(String field, LocalDate value, LocalDate reference) {
        return check(value == null || reference == null || !value.isBefore(reference),
                field, "must not be before " + reference);
    }

    public Validator check(boolean valid, String field, String message) {
        if (!valid) {
            errors.add(new FieldError(field, message));
        }
        return this;
    }

    public boolean hasErrors() {
        return !errors.isEmpty();
    }

    public List<FieldError> errors() {
        return List.copyOf(errors);
    }

    public void throwIfInvalid() {
        if (hasErrors()) {
            throw new ValidationException(errors);
        }
    }

    private static BigDecimal toBigDecimal(Number value) {
        return value instanceof BigDecimal decimal ? decimal : new BigDecimal(value.toString());
    }

}
