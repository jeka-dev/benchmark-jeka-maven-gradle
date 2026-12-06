package com.baeldung.sample.invoice;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.baeldung.sample.common.NotFoundException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class InvoiceGraphQlControllerTest {

    private InvoiceService service;

    private InvoiceGraphQlController controller;

    @BeforeEach
    void setUp() {
        service = InvoiceFixtures.newService();
        controller = new InvoiceGraphQlController(service);
        for (int i = 1; i <= 3; i++) {
            service.create(InvoiceFixtures.validCreateRequest(i));
        }
    }

    @Test
    void queriesSingleResource() {
        assertThat(controller.invoice(2L).id()).isEqualTo(2L);
    }

    @Test
    void queriesResourceList() {
        assertThat(controller.invoices(null, null, null, null)).hasSize(3);
        assertThat(controller.invoices(null, "DRAFT", 0, 2)).hasSize(2);
    }

    @Test
    void changesStatus() {
        assertThat(controller.changeInvoiceStatus(1L, "ISSUED").status()).isEqualTo("ISSUED");
    }

    @Test
    void deletesResource() {
        assertThat(controller.deleteInvoice(1L)).isTrue();
        assertThatThrownBy(() -> controller.invoice(1L)).isInstanceOf(NotFoundException.class);
    }

}
