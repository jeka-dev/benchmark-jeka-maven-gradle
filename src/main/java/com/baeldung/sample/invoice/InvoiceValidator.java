package com.baeldung.sample.invoice;

import org.springframework.stereotype.Component;

import com.baeldung.sample.common.Validator;

@Component
public class InvoiceValidator {

    public void validateCreate(InvoiceCreateRequest request) {
        Validator.create()
                .notBlank("number", request.number())
                .maxLength("number", request.number(), 30)
                .notBlank("customerName", request.customerName())
                .maxLength("customerName", request.customerName(), 120)
                .notNull("amount", request.amount())
                .min("amount", request.amount(), 0)
                .min("taxRate", request.taxRate(), 0)
                .max("taxRate", request.taxRate(), 100)
                .notNull("issueDate", request.issueDate())
                .notBefore("dueDate", request.dueDate(), request.issueDate())
                .throwIfInvalid();
    }

    public void validateUpdate(InvoiceUpdateRequest request) {
        Validator.create()
                .notBlankIfPresent("number", request.number())
                .maxLength("number", request.number(), 30)
                .notBlankIfPresent("customerName", request.customerName())
                .maxLength("customerName", request.customerName(), 120)
                .min("amount", request.amount(), 0)
                .min("taxRate", request.taxRate(), 0)
                .max("taxRate", request.taxRate(), 100)
                .throwIfInvalid();
    }

}
