package com.baeldung.sample.invoice;

import java.util.List;

import org.springframework.stereotype.Component;

@Component
public class InvoiceMapper {

    public InvoiceResponse toResponse(Invoice entity) {
        return new InvoiceResponse(
                entity.id(),
                entity.number(),
                entity.customerName(),
                entity.amount(),
                entity.taxRate(),
                entity.issueDate(),
                entity.dueDate(),
                entity.paidOnline(),
                entity.status().name(),
                entity.status().nextStatuses().stream().map(Enum::name).toList(),
                entity.createdAt(),
                entity.updatedAt());
    }

    public List<InvoiceResponse> toResponses(List<Invoice> entities) {
        return entities.stream().map(this::toResponse).toList();
    }

}
