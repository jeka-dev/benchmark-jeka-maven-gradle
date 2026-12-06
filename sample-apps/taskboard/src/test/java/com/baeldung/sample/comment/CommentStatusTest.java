package com.baeldung.sample.comment;

import org.junit.jupiter.api.Test;

import com.baeldung.sample.common.ValidationException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CommentStatusTest {

    @Test
    void initialStatus() {
        assertThat(CommentStatus.initial()).isEqualTo(CommentStatus.PUBLISHED);
    }

    @Test
    void transitions() {
        assertThat(CommentStatus.PUBLISHED.nextStatuses()).containsExactly(CommentStatus.HIDDEN, CommentStatus.DELETED);
        assertThat(CommentStatus.PUBLISHED.isTerminal()).isFalse();
        assertThat(CommentStatus.HIDDEN.nextStatuses()).containsExactly(CommentStatus.PUBLISHED, CommentStatus.DELETED);
        assertThat(CommentStatus.HIDDEN.isTerminal()).isFalse();
        assertThat(CommentStatus.DELETED.nextStatuses()).isEmpty();
        assertThat(CommentStatus.DELETED.isTerminal()).isTrue();
        assertThat(CommentStatus.PUBLISHED.canTransitionTo(CommentStatus.HIDDEN)).isTrue();
        assertThat(CommentStatus.PUBLISHED.canTransitionTo(CommentStatus.PUBLISHED)).isFalse();
    }

    @Test
    void parseIsLenient() {
        assertThat(CommentStatus.parse(" hidden ")).isEqualTo(CommentStatus.HIDDEN);
    }

    @Test
    void parseRejectsInvalidValues() {
        assertThatThrownBy(() -> CommentStatus.parse(null)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> CommentStatus.parse(" ")).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> CommentStatus.parse("unknown")).isInstanceOf(ValidationException.class)
                .hasMessageContaining("unknown status");
    }

}
