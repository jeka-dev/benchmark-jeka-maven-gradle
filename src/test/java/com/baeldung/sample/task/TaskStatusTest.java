package com.baeldung.sample.task;

import org.junit.jupiter.api.Test;

import com.baeldung.sample.common.ValidationException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TaskStatusTest {

    @Test
    void initialStatus() {
        assertThat(TaskStatus.initial()).isEqualTo(TaskStatus.TODO);
    }

    @Test
    void transitions() {
        assertThat(TaskStatus.TODO.nextStatuses()).containsExactly(TaskStatus.IN_PROGRESS, TaskStatus.CANCELLED);
        assertThat(TaskStatus.TODO.isTerminal()).isFalse();
        assertThat(TaskStatus.IN_PROGRESS.nextStatuses()).containsExactly(TaskStatus.TODO, TaskStatus.DONE, TaskStatus.CANCELLED);
        assertThat(TaskStatus.IN_PROGRESS.isTerminal()).isFalse();
        assertThat(TaskStatus.DONE.nextStatuses()).containsExactly(TaskStatus.ARCHIVED);
        assertThat(TaskStatus.DONE.isTerminal()).isFalse();
        assertThat(TaskStatus.CANCELLED.nextStatuses()).containsExactly(TaskStatus.ARCHIVED);
        assertThat(TaskStatus.CANCELLED.isTerminal()).isFalse();
        assertThat(TaskStatus.ARCHIVED.nextStatuses()).isEmpty();
        assertThat(TaskStatus.ARCHIVED.isTerminal()).isTrue();
        assertThat(TaskStatus.TODO.canTransitionTo(TaskStatus.IN_PROGRESS)).isTrue();
        assertThat(TaskStatus.TODO.canTransitionTo(TaskStatus.TODO)).isFalse();
    }

    @Test
    void parseIsLenient() {
        assertThat(TaskStatus.parse(" in-progress ")).isEqualTo(TaskStatus.IN_PROGRESS);
    }

    @Test
    void parseRejectsInvalidValues() {
        assertThatThrownBy(() -> TaskStatus.parse(null)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> TaskStatus.parse(" ")).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> TaskStatus.parse("unknown")).isInstanceOf(ValidationException.class)
                .hasMessageContaining("unknown status");
    }

}
