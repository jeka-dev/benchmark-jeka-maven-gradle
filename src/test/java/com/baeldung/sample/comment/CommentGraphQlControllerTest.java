package com.baeldung.sample.comment;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.baeldung.sample.common.NotFoundException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CommentGraphQlControllerTest {

    private CommentService service;

    private CommentGraphQlController controller;

    @BeforeEach
    void setUp() {
        service = CommentFixtures.newService();
        controller = new CommentGraphQlController(service);
        for (int i = 1; i <= 3; i++) {
            service.create(CommentFixtures.validCreateRequest(i));
        }
    }

    @Test
    void queriesSingleResource() {
        assertThat(controller.comment(2L).id()).isEqualTo(2L);
    }

    @Test
    void queriesResourceList() {
        assertThat(controller.comments(null, null, null, null)).hasSize(3);
        assertThat(controller.comments(null, "PUBLISHED", 0, 2)).hasSize(2);
    }

    @Test
    void changesStatus() {
        assertThat(controller.changeCommentStatus(1L, "HIDDEN").status()).isEqualTo("HIDDEN");
    }

    @Test
    void deletesResource() {
        assertThat(controller.deleteComment(1L)).isTrue();
        assertThatThrownBy(() -> controller.comment(1L)).isInstanceOf(NotFoundException.class);
    }

}
