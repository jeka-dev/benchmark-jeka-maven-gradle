package com.baeldung.sample.invoice;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.baeldung.sample.common.ConflictException;
import com.baeldung.sample.common.FieldError;
import com.baeldung.sample.common.NotFoundException;
import com.baeldung.sample.common.Page;
import com.baeldung.sample.common.PageRequest;
import com.baeldung.sample.common.ValidationException;

import static com.baeldung.sample.invoice.InvoiceFixtures.NOW;
import static com.baeldung.sample.invoice.InvoiceFixtures.validCreateRequest;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

class InvoiceServiceTest {

    private InvoiceService service;

    @BeforeEach
    void setUp() {
        service = InvoiceFixtures.newService();
    }

    private void createThree() {
        for (int i = 1; i <= 3; i++) {
            service.create(validCreateRequest(i));
        }
    }

    @Test
    void createAssignsIdStatusAndTimestamps() {
        int i = 1;
        InvoiceResponse created = service.create(validCreateRequest(i));
        assertThat(created.id()).isEqualTo(1L);
        assertThat(created.status()).isEqualTo("DRAFT");
        assertThat(created.nextStatuses()).containsExactly("ISSUED", "VOID");
        assertThat(created.createdAt()).isEqualTo(NOW);
        assertThat(created.updatedAt()).isEqualTo(NOW);
        assertThat(created.number()).isEqualTo("number " + i);
        assertThat(created.customerName()).isEqualTo("customerName " + i);
        assertThat(created.amount()).isEqualByComparingTo(new BigDecimal(i * 10 + ".50"));
        assertThat(created.taxRate()).isEqualByComparingTo(new BigDecimal(i * 10 + ".50"));
        assertThat(created.issueDate()).isEqualTo(LocalDate.of(2026, 3, 1).plusDays(i));
        assertThat(created.dueDate()).isEqualTo(LocalDate.of(2026, 3, 1).plusDays(i));
        assertThat(created.paidOnline()).isEqualTo(i % 2 == 0);
    }

    @Test
    void createAppliesDefaultsForOptionalFields() {
        InvoiceResponse created = service.create(InvoiceFixtures.requiredOnlyCreateRequest(1));
        assertThat(created.taxRate()).isNull();
        assertThat(created.dueDate()).isNull();
        assertThat(created.paidOnline()).isEqualTo(false);
    }

    @Test
    void createRejectsInvalidRequest() {
        assertThatThrownBy(() -> service.create(new InvoiceCreateRequest(null, null, null, null, null, null, null)))
                .isInstanceOfSatisfying(ValidationException.class, e -> assertThat(e.errors())
                        .extracting(FieldError::field)
                        .contains("number", "customerName", "amount", "issueDate"));
    }

    @Test
    void createRejectsDuplicateNumber() {
        service.create(validCreateRequest(1));
        assertThatThrownBy(() -> service.create(validCreateRequest(1)))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("already exists");
    }

    @Test
    void updateRejectsDuplicateNumber() {
        service.create(validCreateRequest(1));
        InvoiceResponse second = service.create(validCreateRequest(2));
        int i = 1;
        InvoiceUpdateRequest request = new InvoiceUpdateRequest("number " + i, "updated customerName", new BigDecimal("99.99"), new BigDecimal("99.99"), LocalDate.of(2027, 1, 1), LocalDate.of(2027, 1, 1), true);
        assertThatThrownBy(() -> service.update(second.id(), request)).isInstanceOf(ConflictException.class);
    }

    @Test
    void updateAcceptsOwnNumberWithDifferentCase() {
        InvoiceResponse created = service.create(validCreateRequest(1));
        InvoiceUpdateRequest request = new InvoiceUpdateRequest(created.number().toUpperCase(), null, null, null, null, null, null);
        assertThat(service.update(created.id(), request).number()).isEqualTo(created.number().toUpperCase());
    }

    @Test
    void getReturnsExistingResource() {
        InvoiceResponse created = service.create(validCreateRequest(1));
        assertThat(service.get(created.id())).isEqualTo(created);
    }

    @Test
    void getRejectsUnknownId() {
        assertThatThrownBy(() -> service.get(404L))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Invoice 404 not found");
    }

    @Test
    void updateChangesProvidedFields() {
        InvoiceResponse created = service.create(validCreateRequest(1));
        InvoiceResponse updated = service.update(created.id(), InvoiceFixtures.fullUpdateRequest());
        assertThat(updated.number()).isEqualTo("updated number");
        assertThat(updated.customerName()).isEqualTo("updated customerName");
        assertThat(updated.amount()).isEqualByComparingTo(new BigDecimal("99.99"));
        assertThat(updated.taxRate()).isEqualByComparingTo(new BigDecimal("99.99"));
        assertThat(updated.issueDate()).isEqualTo(LocalDate.of(2027, 1, 1));
        assertThat(updated.dueDate()).isEqualTo(LocalDate.of(2027, 1, 1));
        assertThat(updated.paidOnline()).isEqualTo(true);
        assertThat(updated.status()).isEqualTo(created.status());
    }

    @Test
    void updateWithEmptyRequestKeepsValues() {
        InvoiceResponse created = service.create(validCreateRequest(1));
        InvoiceResponse kept = service.update(created.id(), InvoiceFixtures.emptyUpdateRequest());
        assertThat(kept.number()).isEqualTo(created.number());
        assertThat(kept.customerName()).isEqualTo(created.customerName());
        assertThat(kept.amount()).isEqualByComparingTo(created.amount());
        assertThat(kept.taxRate()).isEqualByComparingTo(created.taxRate());
        assertThat(kept.issueDate()).isEqualTo(created.issueDate());
        assertThat(kept.dueDate()).isEqualTo(created.dueDate());
        assertThat(kept.paidOnline()).isEqualTo(created.paidOnline());
    }

    @Test
    void updateRejectsUnknownId() {
        assertThatThrownBy(() -> service.update(404L, InvoiceFixtures.fullUpdateRequest()))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void updateRejectsTerminalResource() {
        InvoiceResponse created = service.create(validCreateRequest(1));
        service.changeStatus(created.id(), InvoiceStatus.VOID);
        assertThatThrownBy(() -> service.update(created.id(), InvoiceFixtures.fullUpdateRequest()))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("can no longer be modified");
    }

    @Test
    void deleteRemovesResource() {
        InvoiceResponse created = service.create(validCreateRequest(1));
        service.delete(created.id());
        assertThatThrownBy(() -> service.get(created.id())).isInstanceOf(NotFoundException.class);
    }

    @Test
    void deleteRejectsUnknownId() {
        assertThatThrownBy(() -> service.delete(404L)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void searchFiltersByText() {
        createThree();
        int i = 2;
        String text = ("number " + i).toUpperCase();
        Page<InvoiceResponse> page = service.search(new InvoiceSearchCriteria(text, null), PageRequest.defaults());
        assertThat(page.content()).extracting(InvoiceResponse::id).containsExactly(2L);
        assertThat(service.search(new InvoiceSearchCriteria("no-match-anywhere", null), PageRequest.defaults()).content())
                .isEmpty();
    }

    @Test
    void searchFiltersByStatus() {
        createThree();
        service.changeStatus(1L, InvoiceStatus.ISSUED);
        Page<InvoiceResponse> page = service.search(InvoiceSearchCriteria.of(null, "ISSUED"), PageRequest.defaults());
        assertThat(page.content()).extracting(InvoiceResponse::id).containsExactly(1L);
        assertThat(service.search(InvoiceSearchCriteria.all(), PageRequest.defaults()).totalElements()).isEqualTo(3);
    }

    @Test
    void searchSortsByEveryField() {
        createThree();
        for (String field : InvoiceService.sortableFields()) {
            for (String direction : List.of("asc", "desc")) {
                assertThat(service.search(InvoiceSearchCriteria.all(), PageRequest.of(0, 10, field, direction)).content())
                        .hasSize(3);
            }
        }
        assertThat(service.search(InvoiceSearchCriteria.all(), PageRequest.of(0, 10, "id", "desc")).content())
                .extracting(InvoiceResponse::id).containsExactly(3L, 2L, 1L);
    }

    @Test
    void searchRejectsUnknownSortField() {
        assertThatThrownBy(() -> service.search(InvoiceSearchCriteria.all(), PageRequest.of(0, 10, "unknown", null)))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void searchPaginates() {
        for (int i = 1; i <= 5; i++) {
            service.create(validCreateRequest(i));
        }
        Page<InvoiceResponse> page = service.search(InvoiceSearchCriteria.all(), PageRequest.of(1, 2, "id", "asc"));
        assertThat(page.content()).extracting(InvoiceResponse::id).containsExactly(3L, 4L);
        assertThat(page.totalElements()).isEqualTo(5);
        assertThat(page.totalPages()).isEqualTo(3);
    }

    @Test
    void changeStatusFollowsAllowedTransitions() {
        InvoiceResponse created = service.create(validCreateRequest(1));
        InvoiceResponse changed = service.changeStatus(created.id(), InvoiceStatus.ISSUED);
        assertThat(changed.status()).isEqualTo("ISSUED");
    }

    @Test
    void changeStatusRejectsForbiddenTransition() {
        InvoiceResponse created = service.create(validCreateRequest(1));
        assertThatThrownBy(() -> service.changeStatus(created.id(), InvoiceStatus.DRAFT))
                .isInstanceOf(ConflictException.class);
        assertThatThrownBy(() -> service.changeStatus(404L, InvoiceStatus.ISSUED))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void statisticsAggregatesResources() {
        createThree();
        service.changeStatus(1L, InvoiceStatus.ISSUED);
        InvoiceStatistics statistics = service.statistics();
        assertThat(statistics.total()).isEqualTo(3);
        assertThat(statistics.byStatus()).containsEntry("DRAFT", 2L).containsEntry("ISSUED", 1L);
        assertThat(statistics.amountTotal()).isEqualByComparingTo(new BigDecimal("61.50"));
        assertThat(statistics.taxRateTotal()).isEqualByComparingTo(new BigDecimal("61.50"));
        assertThat(statistics.paidOnlineCount()).isEqualTo(1L);
    }

}
