package com.baeldung.sample.member;

import org.junit.jupiter.api.Test;

import com.baeldung.sample.common.ValidationException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MemberStatusTest {

    @Test
    void initialStatus() {
        assertThat(MemberStatus.initial()).isEqualTo(MemberStatus.INVITED);
    }

    @Test
    void transitions() {
        assertThat(MemberStatus.INVITED.nextStatuses()).containsExactly(MemberStatus.ACTIVE, MemberStatus.REVOKED);
        assertThat(MemberStatus.INVITED.isTerminal()).isFalse();
        assertThat(MemberStatus.ACTIVE.nextStatuses()).containsExactly(MemberStatus.SUSPENDED, MemberStatus.LEFT);
        assertThat(MemberStatus.ACTIVE.isTerminal()).isFalse();
        assertThat(MemberStatus.SUSPENDED.nextStatuses()).containsExactly(MemberStatus.ACTIVE, MemberStatus.LEFT);
        assertThat(MemberStatus.SUSPENDED.isTerminal()).isFalse();
        assertThat(MemberStatus.REVOKED.nextStatuses()).isEmpty();
        assertThat(MemberStatus.REVOKED.isTerminal()).isTrue();
        assertThat(MemberStatus.LEFT.nextStatuses()).isEmpty();
        assertThat(MemberStatus.LEFT.isTerminal()).isTrue();
        assertThat(MemberStatus.INVITED.canTransitionTo(MemberStatus.ACTIVE)).isTrue();
        assertThat(MemberStatus.INVITED.canTransitionTo(MemberStatus.INVITED)).isFalse();
    }

    @Test
    void parseIsLenient() {
        assertThat(MemberStatus.parse(" active ")).isEqualTo(MemberStatus.ACTIVE);
    }

    @Test
    void parseRejectsInvalidValues() {
        assertThatThrownBy(() -> MemberStatus.parse(null)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> MemberStatus.parse(" ")).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> MemberStatus.parse("unknown")).isInstanceOf(ValidationException.class)
                .hasMessageContaining("unknown status");
    }

}
