package com.baeldung.sample.tag;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.baeldung.sample.common.NotFoundException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TagGraphQlControllerTest {

    private TagService service;

    private TagGraphQlController controller;

    @BeforeEach
    void setUp() {
        service = TagFixtures.newService();
        controller = new TagGraphQlController(service);
        for (int i = 1; i <= 3; i++) {
            service.create(TagFixtures.validCreateRequest(i));
        }
    }

    @Test
    void queriesSingleResource() {
        assertThat(controller.tag(2L).id()).isEqualTo(2L);
    }

    @Test
    void queriesResourceList() {
        assertThat(controller.tags(null, null, null, null)).hasSize(3);
        assertThat(controller.tags(null, "ACTIVE", 0, 2)).hasSize(2);
    }

    @Test
    void changesStatus() {
        assertThat(controller.changeTagStatus(1L, "DEPRECATED").status()).isEqualTo("DEPRECATED");
    }

    @Test
    void deletesResource() {
        assertThat(controller.deleteTag(1L)).isTrue();
        assertThatThrownBy(() -> controller.tag(1L)).isInstanceOf(NotFoundException.class);
    }

}
