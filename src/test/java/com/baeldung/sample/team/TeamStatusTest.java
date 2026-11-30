package com.baeldung.sample.team;

import org.junit.jupiter.api.Test;

import com.baeldung.sample.common.ValidationException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TeamStatusTest {

    @Test
    void initialStatus() {
        assertThat(TeamStatus.initial()).isEqualTo(TeamStatus.FORMING);
    }

    @Test
    void transitions() {
        assertThat(TeamStatus.FORMING.nextStatuses()).containsExactly(TeamStatus.ACTIVE, TeamStatus.DISBANDED);
        assertThat(TeamStatus.FORMING.isTerminal()).isFalse();
        assertThat(TeamStatus.ACTIVE.nextStatuses()).containsExactly(TeamStatus.DISBANDED);
        assertThat(TeamStatus.ACTIVE.isTerminal()).isFalse();
        assertThat(TeamStatus.DISBANDED.nextStatuses()).isEmpty();
        assertThat(TeamStatus.DISBANDED.isTerminal()).isTrue();
        assertThat(TeamStatus.FORMING.canTransitionTo(TeamStatus.ACTIVE)).isTrue();
        assertThat(TeamStatus.FORMING.canTransitionTo(TeamStatus.FORMING)).isFalse();
    }

    @Test
    void parseIsLenient() {
        assertThat(TeamStatus.parse(" active ")).isEqualTo(TeamStatus.ACTIVE);
    }

    @Test
    void parseRejectsInvalidValues() {
        assertThatThrownBy(() -> TeamStatus.parse(null)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> TeamStatus.parse(" ")).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> TeamStatus.parse("unknown")).isInstanceOf(ValidationException.class)
                .hasMessageContaining("unknown status");
    }

}
