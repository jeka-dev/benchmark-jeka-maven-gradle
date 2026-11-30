package com.baeldung.sample.project;

import org.junit.jupiter.api.Test;

import com.baeldung.sample.common.ValidationException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ProjectStatusTest {

    @Test
    void initialStatus() {
        assertThat(ProjectStatus.initial()).isEqualTo(ProjectStatus.DRAFT);
    }

    @Test
    void transitions() {
        assertThat(ProjectStatus.DRAFT.nextStatuses()).containsExactly(ProjectStatus.ACTIVE, ProjectStatus.CANCELLED);
        assertThat(ProjectStatus.DRAFT.isTerminal()).isFalse();
        assertThat(ProjectStatus.ACTIVE.nextStatuses()).containsExactly(ProjectStatus.ON_HOLD, ProjectStatus.COMPLETED, ProjectStatus.CANCELLED);
        assertThat(ProjectStatus.ACTIVE.isTerminal()).isFalse();
        assertThat(ProjectStatus.ON_HOLD.nextStatuses()).containsExactly(ProjectStatus.ACTIVE, ProjectStatus.CANCELLED);
        assertThat(ProjectStatus.ON_HOLD.isTerminal()).isFalse();
        assertThat(ProjectStatus.COMPLETED.nextStatuses()).isEmpty();
        assertThat(ProjectStatus.COMPLETED.isTerminal()).isTrue();
        assertThat(ProjectStatus.CANCELLED.nextStatuses()).isEmpty();
        assertThat(ProjectStatus.CANCELLED.isTerminal()).isTrue();
        assertThat(ProjectStatus.DRAFT.canTransitionTo(ProjectStatus.ACTIVE)).isTrue();
        assertThat(ProjectStatus.DRAFT.canTransitionTo(ProjectStatus.DRAFT)).isFalse();
    }

    @Test
    void parseIsLenient() {
        assertThat(ProjectStatus.parse(" active ")).isEqualTo(ProjectStatus.ACTIVE);
    }

    @Test
    void parseRejectsInvalidValues() {
        assertThatThrownBy(() -> ProjectStatus.parse(null)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> ProjectStatus.parse(" ")).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> ProjectStatus.parse("unknown")).isInstanceOf(ValidationException.class)
                .hasMessageContaining("unknown status");
    }

}
