package com.baeldung.sample.invoice;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;

import com.baeldung.sample.common.FieldError;
import com.baeldung.sample.common.ValidationException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class InvoiceValidatorTest {

    private final InvoiceValidator validator = new InvoiceValidator();

    @Test
    void acceptsValidRequests() {
        assertThatCode(() -> validator.validateCreate(InvoiceFixtures.validCreateRequest(1))).doesNotThrowAnyException();
        assertThatCode(() -> validator.validateCreate(InvoiceFixtures.requiredOnlyCreateRequest(1))).doesNotThrowAnyException();
        assertThatCode(() -> validator.validateUpdate(InvoiceFixtures.fullUpdateRequest())).doesNotThrowAnyException();
        assertThatCode(() -> validator.validateUpdate(InvoiceFixtures.emptyUpdateRequest())).doesNotThrowAnyException();
    }

    @Test
    void createRejectsNumberNull() {
        int i = 1;
        var request = new InvoiceCreateRequest(null, "customerName " + i, new BigDecimal(i * 10 + ".50"), new BigDecimal(i * 10 + ".50"), LocalDate.of(2026, 3, 1).plusDays(i), LocalDate.of(2026, 3, 1).plusDays(i), i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "number");
    }

    @Test
    void createRejectsNumberBlank() {
        int i = 1;
        var request = new InvoiceCreateRequest("   ", "customerName " + i, new BigDecimal(i * 10 + ".50"), new BigDecimal(i * 10 + ".50"), LocalDate.of(2026, 3, 1).plusDays(i), LocalDate.of(2026, 3, 1).plusDays(i), i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "number");
    }

    @Test
    void createRejectsNumberTooLong() {
        int i = 1;
        var request = new InvoiceCreateRequest("x".repeat(31), "customerName " + i, new BigDecimal(i * 10 + ".50"), new BigDecimal(i * 10 + ".50"), LocalDate.of(2026, 3, 1).plusDays(i), LocalDate.of(2026, 3, 1).plusDays(i), i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "number");
    }

    @Test
    void createRejectsCustomerNameNull() {
        int i = 1;
        var request = new InvoiceCreateRequest("number " + i, null, new BigDecimal(i * 10 + ".50"), new BigDecimal(i * 10 + ".50"), LocalDate.of(2026, 3, 1).plusDays(i), LocalDate.of(2026, 3, 1).plusDays(i), i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "customerName");
    }

    @Test
    void createRejectsCustomerNameBlank() {
        int i = 1;
        var request = new InvoiceCreateRequest("number " + i, "   ", new BigDecimal(i * 10 + ".50"), new BigDecimal(i * 10 + ".50"), LocalDate.of(2026, 3, 1).plusDays(i), LocalDate.of(2026, 3, 1).plusDays(i), i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "customerName");
    }

    @Test
    void createRejectsCustomerNameTooLong() {
        int i = 1;
        var request = new InvoiceCreateRequest("number " + i, "x".repeat(121), new BigDecimal(i * 10 + ".50"), new BigDecimal(i * 10 + ".50"), LocalDate.of(2026, 3, 1).plusDays(i), LocalDate.of(2026, 3, 1).plusDays(i), i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "customerName");
    }

    @Test
    void createRejectsAmountNull() {
        int i = 1;
        var request = new InvoiceCreateRequest("number " + i, "customerName " + i, null, new BigDecimal(i * 10 + ".50"), LocalDate.of(2026, 3, 1).plusDays(i), LocalDate.of(2026, 3, 1).plusDays(i), i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "amount");
    }

    @Test
    void createRejectsAmountBelowMinimum() {
        int i = 1;
        var request = new InvoiceCreateRequest("number " + i, "customerName " + i, new BigDecimal("-1"), new BigDecimal(i * 10 + ".50"), LocalDate.of(2026, 3, 1).plusDays(i), LocalDate.of(2026, 3, 1).plusDays(i), i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "amount");
    }

    @Test
    void createRejectsTaxRateBelowMinimum() {
        int i = 1;
        var request = new InvoiceCreateRequest("number " + i, "customerName " + i, new BigDecimal(i * 10 + ".50"), new BigDecimal("-1"), LocalDate.of(2026, 3, 1).plusDays(i), LocalDate.of(2026, 3, 1).plusDays(i), i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "taxRate");
    }

    @Test
    void createRejectsTaxRateAboveMaximum() {
        int i = 1;
        var request = new InvoiceCreateRequest("number " + i, "customerName " + i, new BigDecimal(i * 10 + ".50"), new BigDecimal("101"), LocalDate.of(2026, 3, 1).plusDays(i), LocalDate.of(2026, 3, 1).plusDays(i), i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "taxRate");
    }

    @Test
    void createRejectsIssueDateNull() {
        int i = 1;
        var request = new InvoiceCreateRequest("number " + i, "customerName " + i, new BigDecimal(i * 10 + ".50"), new BigDecimal(i * 10 + ".50"), null, LocalDate.of(2026, 3, 1).plusDays(i), i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "issueDate");
    }

    @Test
    void createRejectsDueDateBeforeIssueDate() {
        int i = 1;
        var request = new InvoiceCreateRequest("number " + i, "customerName " + i, new BigDecimal(i * 10 + ".50"), new BigDecimal(i * 10 + ".50"), LocalDate.of(2026, 3, 1).plusDays(i), LocalDate.of(2020, 1, 1), i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "dueDate");
    }

    @Test
    void updateRejectsNumberBlank() {
        var request = new InvoiceUpdateRequest("   ", "updated customerName", new BigDecimal("99.99"), new BigDecimal("99.99"), LocalDate.of(2027, 1, 1), LocalDate.of(2027, 1, 1), true);
        assertInvalid(() -> validator.validateUpdate(request), "number");
    }

    @Test
    void updateRejectsNumberTooLong() {
        var request = new InvoiceUpdateRequest("x".repeat(31), "updated customerName", new BigDecimal("99.99"), new BigDecimal("99.99"), LocalDate.of(2027, 1, 1), LocalDate.of(2027, 1, 1), true);
        assertInvalid(() -> validator.validateUpdate(request), "number");
    }

    @Test
    void updateRejectsCustomerNameBlank() {
        var request = new InvoiceUpdateRequest("updated number", "   ", new BigDecimal("99.99"), new BigDecimal("99.99"), LocalDate.of(2027, 1, 1), LocalDate.of(2027, 1, 1), true);
        assertInvalid(() -> validator.validateUpdate(request), "customerName");
    }

    @Test
    void updateRejectsCustomerNameTooLong() {
        var request = new InvoiceUpdateRequest("updated number", "x".repeat(121), new BigDecimal("99.99"), new BigDecimal("99.99"), LocalDate.of(2027, 1, 1), LocalDate.of(2027, 1, 1), true);
        assertInvalid(() -> validator.validateUpdate(request), "customerName");
    }

    @Test
    void updateRejectsAmountBelowMinimum() {
        var request = new InvoiceUpdateRequest("updated number", "updated customerName", new BigDecimal("-1"), new BigDecimal("99.99"), LocalDate.of(2027, 1, 1), LocalDate.of(2027, 1, 1), true);
        assertInvalid(() -> validator.validateUpdate(request), "amount");
    }

    @Test
    void updateRejectsTaxRateBelowMinimum() {
        var request = new InvoiceUpdateRequest("updated number", "updated customerName", new BigDecimal("99.99"), new BigDecimal("-1"), LocalDate.of(2027, 1, 1), LocalDate.of(2027, 1, 1), true);
        assertInvalid(() -> validator.validateUpdate(request), "taxRate");
    }

    @Test
    void updateRejectsTaxRateAboveMaximum() {
        var request = new InvoiceUpdateRequest("updated number", "updated customerName", new BigDecimal("99.99"), new BigDecimal("101"), LocalDate.of(2027, 1, 1), LocalDate.of(2027, 1, 1), true);
        assertInvalid(() -> validator.validateUpdate(request), "taxRate");
    }

    private static void assertInvalid(ThrowingCallable call, String field) {
        assertThatThrownBy(call).isInstanceOfSatisfying(ValidationException.class,
                e -> assertThat(e.errors()).extracting(FieldError::field).contains(field));
    }

}
