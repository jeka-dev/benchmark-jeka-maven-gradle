package com.baeldung.sample.milestone;

import org.junit.jupiter.api.Test;

import com.baeldung.sample.common.ValidationException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MilestoneStatusTest {

    @Test
    void initialStatus() {
        assertThat(MilestoneStatus.initial()).isEqualTo(MilestoneStatus.PLANNED);
    }

    @Test
    void transitions() {
        assertThat(MilestoneStatus.PLANNED.nextStatuses()).containsExactly(MilestoneStatus.IN_PROGRESS, MilestoneStatus.DROPPED);
        assertThat(MilestoneStatus.PLANNED.isTerminal()).isFalse();
        assertThat(MilestoneStatus.IN_PROGRESS.nextStatuses()).containsExactly(MilestoneStatus.REACHED, MilestoneStatus.MISSED);
        assertThat(MilestoneStatus.IN_PROGRESS.isTerminal()).isFalse();
        assertThat(MilestoneStatus.REACHED.nextStatuses()).isEmpty();
        assertThat(MilestoneStatus.REACHED.isTerminal()).isTrue();
        assertThat(MilestoneStatus.MISSED.nextStatuses()).isEmpty();
        assertThat(MilestoneStatus.MISSED.isTerminal()).isTrue();
        assertThat(MilestoneStatus.DROPPED.nextStatuses()).isEmpty();
        assertThat(MilestoneStatus.DROPPED.isTerminal()).isTrue();
        assertThat(MilestoneStatus.PLANNED.canTransitionTo(MilestoneStatus.IN_PROGRESS)).isTrue();
        assertThat(MilestoneStatus.PLANNED.canTransitionTo(MilestoneStatus.PLANNED)).isFalse();
    }

    @Test
    void parseIsLenient() {
        assertThat(MilestoneStatus.parse(" in-progress ")).isEqualTo(MilestoneStatus.IN_PROGRESS);
    }

    @Test
    void parseRejectsInvalidValues() {
        assertThatThrownBy(() -> MilestoneStatus.parse(null)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> MilestoneStatus.parse(" ")).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> MilestoneStatus.parse("unknown")).isInstanceOf(ValidationException.class)
                .hasMessageContaining("unknown status");
    }

}
