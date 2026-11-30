package com.baeldung.sample.notification;

import org.junit.jupiter.api.Test;

import com.baeldung.sample.common.ValidationException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class NotificationStatusTest {

    @Test
    void initialStatus() {
        assertThat(NotificationStatus.initial()).isEqualTo(NotificationStatus.PENDING);
    }

    @Test
    void transitions() {
        assertThat(NotificationStatus.PENDING.nextStatuses()).containsExactly(NotificationStatus.SENT, NotificationStatus.FAILED);
        assertThat(NotificationStatus.PENDING.isTerminal()).isFalse();
        assertThat(NotificationStatus.SENT.nextStatuses()).containsExactly(NotificationStatus.READ);
        assertThat(NotificationStatus.SENT.isTerminal()).isFalse();
        assertThat(NotificationStatus.FAILED.nextStatuses()).containsExactly(NotificationStatus.PENDING);
        assertThat(NotificationStatus.FAILED.isTerminal()).isFalse();
        assertThat(NotificationStatus.READ.nextStatuses()).isEmpty();
        assertThat(NotificationStatus.READ.isTerminal()).isTrue();
        assertThat(NotificationStatus.PENDING.canTransitionTo(NotificationStatus.SENT)).isTrue();
        assertThat(NotificationStatus.PENDING.canTransitionTo(NotificationStatus.PENDING)).isFalse();
    }

    @Test
    void parseIsLenient() {
        assertThat(NotificationStatus.parse(" sent ")).isEqualTo(NotificationStatus.SENT);
    }

    @Test
    void parseRejectsInvalidValues() {
        assertThatThrownBy(() -> NotificationStatus.parse(null)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> NotificationStatus.parse(" ")).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> NotificationStatus.parse("unknown")).isInstanceOf(ValidationException.class)
                .hasMessageContaining("unknown status");
    }

}
