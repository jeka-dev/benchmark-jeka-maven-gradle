package com.baeldung.sample.attachment;

import org.junit.jupiter.api.Test;

import com.baeldung.sample.common.ValidationException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AttachmentStatusTest {

    @Test
    void initialStatus() {
        assertThat(AttachmentStatus.initial()).isEqualTo(AttachmentStatus.UPLOADING);
    }

    @Test
    void transitions() {
        assertThat(AttachmentStatus.UPLOADING.nextStatuses()).containsExactly(AttachmentStatus.AVAILABLE, AttachmentStatus.FAILED);
        assertThat(AttachmentStatus.UPLOADING.isTerminal()).isFalse();
        assertThat(AttachmentStatus.AVAILABLE.nextStatuses()).containsExactly(AttachmentStatus.QUARANTINED, AttachmentStatus.DELETED);
        assertThat(AttachmentStatus.AVAILABLE.isTerminal()).isFalse();
        assertThat(AttachmentStatus.QUARANTINED.nextStatuses()).containsExactly(AttachmentStatus.AVAILABLE, AttachmentStatus.DELETED);
        assertThat(AttachmentStatus.QUARANTINED.isTerminal()).isFalse();
        assertThat(AttachmentStatus.FAILED.nextStatuses()).isEmpty();
        assertThat(AttachmentStatus.FAILED.isTerminal()).isTrue();
        assertThat(AttachmentStatus.DELETED.nextStatuses()).isEmpty();
        assertThat(AttachmentStatus.DELETED.isTerminal()).isTrue();
        assertThat(AttachmentStatus.UPLOADING.canTransitionTo(AttachmentStatus.AVAILABLE)).isTrue();
        assertThat(AttachmentStatus.UPLOADING.canTransitionTo(AttachmentStatus.UPLOADING)).isFalse();
    }

    @Test
    void parseIsLenient() {
        assertThat(AttachmentStatus.parse(" available ")).isEqualTo(AttachmentStatus.AVAILABLE);
    }

    @Test
    void parseRejectsInvalidValues() {
        assertThatThrownBy(() -> AttachmentStatus.parse(null)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> AttachmentStatus.parse(" ")).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> AttachmentStatus.parse("unknown")).isInstanceOf(ValidationException.class)
                .hasMessageContaining("unknown status");
    }

}
