package com.baeldung.sample.attachment;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.baeldung.sample.common.NotFoundException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AttachmentGraphQlControllerTest {

    private AttachmentService service;

    private AttachmentGraphQlController controller;

    @BeforeEach
    void setUp() {
        service = AttachmentFixtures.newService();
        controller = new AttachmentGraphQlController(service);
        for (int i = 1; i <= 3; i++) {
            service.create(AttachmentFixtures.validCreateRequest(i));
        }
    }

    @Test
    void queriesSingleResource() {
        assertThat(controller.attachment(2L).id()).isEqualTo(2L);
    }

    @Test
    void queriesResourceList() {
        assertThat(controller.attachments(null, null, null, null)).hasSize(3);
        assertThat(controller.attachments(null, "UPLOADING", 0, 2)).hasSize(2);
    }

    @Test
    void changesStatus() {
        assertThat(controller.changeAttachmentStatus(1L, "AVAILABLE").status()).isEqualTo("AVAILABLE");
    }

    @Test
    void deletesResource() {
        assertThat(controller.deleteAttachment(1L)).isTrue();
        assertThatThrownBy(() -> controller.attachment(1L)).isInstanceOf(NotFoundException.class);
    }

}
