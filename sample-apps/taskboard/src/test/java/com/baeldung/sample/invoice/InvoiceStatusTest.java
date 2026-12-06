package com.baeldung.sample.invoice;

import org.junit.jupiter.api.Test;

import com.baeldung.sample.common.ValidationException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class InvoiceStatusTest {

    @Test
    void initialStatus() {
        assertThat(InvoiceStatus.initial()).isEqualTo(InvoiceStatus.DRAFT);
    }

    @Test
    void transitions() {
        assertThat(InvoiceStatus.DRAFT.nextStatuses()).containsExactly(InvoiceStatus.ISSUED, InvoiceStatus.VOID);
        assertThat(InvoiceStatus.DRAFT.isTerminal()).isFalse();
        assertThat(InvoiceStatus.ISSUED.nextStatuses()).containsExactly(InvoiceStatus.OVERDUE, InvoiceStatus.PAID, InvoiceStatus.VOID);
        assertThat(InvoiceStatus.ISSUED.isTerminal()).isFalse();
        assertThat(InvoiceStatus.OVERDUE.nextStatuses()).containsExactly(InvoiceStatus.PAID, InvoiceStatus.VOID);
        assertThat(InvoiceStatus.OVERDUE.isTerminal()).isFalse();
        assertThat(InvoiceStatus.PAID.nextStatuses()).isEmpty();
        assertThat(InvoiceStatus.PAID.isTerminal()).isTrue();
        assertThat(InvoiceStatus.VOID.nextStatuses()).isEmpty();
        assertThat(InvoiceStatus.VOID.isTerminal()).isTrue();
        assertThat(InvoiceStatus.DRAFT.canTransitionTo(InvoiceStatus.ISSUED)).isTrue();
        assertThat(InvoiceStatus.DRAFT.canTransitionTo(InvoiceStatus.DRAFT)).isFalse();
    }

    @Test
    void parseIsLenient() {
        assertThat(InvoiceStatus.parse(" issued ")).isEqualTo(InvoiceStatus.ISSUED);
    }

    @Test
    void parseRejectsInvalidValues() {
        assertThatThrownBy(() -> InvoiceStatus.parse(null)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> InvoiceStatus.parse(" ")).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> InvoiceStatus.parse("unknown")).isInstanceOf(ValidationException.class)
                .hasMessageContaining("unknown status");
    }

}
