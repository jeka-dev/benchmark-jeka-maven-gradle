package com.baeldung.sample.invoice;

import java.util.List;

import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

import com.baeldung.sample.common.PageRequest;

@Controller
public class InvoiceGraphQlController {

    private final InvoiceService service;

    public InvoiceGraphQlController(InvoiceService service) {
        this.service = service;
    }

    @QueryMapping("invoice")
    public InvoiceResponse invoice(@Argument("id") Long id) {
        return service.get(id);
    }

    @QueryMapping("invoices")
    public List<InvoiceResponse> invoices(@Argument("query") String query, @Argument("status") String status,
            @Argument("page") Integer page, @Argument("size") Integer size) {
        return service.search(InvoiceSearchCriteria.of(query, status), PageRequest.of(page, size, null, null)).content();
    }

    @MutationMapping("changeInvoiceStatus")
    public InvoiceResponse changeInvoiceStatus(@Argument("id") Long id, @Argument("status") String status) {
        return service.changeStatus(id, InvoiceStatus.parse(status));
    }

    @MutationMapping("deleteInvoice")
    public boolean deleteInvoice(@Argument("id") Long id) {
        service.delete(id);
        return true;
    }

}
