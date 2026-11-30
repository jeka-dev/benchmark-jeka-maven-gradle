package com.baeldung.sample.tag;

import org.junit.jupiter.api.Test;

import com.baeldung.sample.common.ValidationException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TagStatusTest {

    @Test
    void initialStatus() {
        assertThat(TagStatus.initial()).isEqualTo(TagStatus.ACTIVE);
    }

    @Test
    void transitions() {
        assertThat(TagStatus.ACTIVE.nextStatuses()).containsExactly(TagStatus.DEPRECATED);
        assertThat(TagStatus.ACTIVE.isTerminal()).isFalse();
        assertThat(TagStatus.DEPRECATED.nextStatuses()).containsExactly(TagStatus.ACTIVE, TagStatus.REMOVED);
        assertThat(TagStatus.DEPRECATED.isTerminal()).isFalse();
        assertThat(TagStatus.REMOVED.nextStatuses()).isEmpty();
        assertThat(TagStatus.REMOVED.isTerminal()).isTrue();
        assertThat(TagStatus.ACTIVE.canTransitionTo(TagStatus.DEPRECATED)).isTrue();
        assertThat(TagStatus.ACTIVE.canTransitionTo(TagStatus.ACTIVE)).isFalse();
    }

    @Test
    void parseIsLenient() {
        assertThat(TagStatus.parse(" deprecated ")).isEqualTo(TagStatus.DEPRECATED);
    }

    @Test
    void parseRejectsInvalidValues() {
        assertThatThrownBy(() -> TagStatus.parse(null)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> TagStatus.parse(" ")).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> TagStatus.parse("unknown")).isInstanceOf(ValidationException.class)
                .hasMessageContaining("unknown status");
    }

}
