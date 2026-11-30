package com.baeldung.sample.project;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.baeldung.sample.common.NotFoundException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ProjectGraphQlControllerTest {

    private ProjectService service;

    private ProjectGraphQlController controller;

    @BeforeEach
    void setUp() {
        service = ProjectFixtures.newService();
        controller = new ProjectGraphQlController(service);
        for (int i = 1; i <= 3; i++) {
            service.create(ProjectFixtures.validCreateRequest(i));
        }
    }

    @Test
    void queriesSingleResource() {
        assertThat(controller.project(2L).id()).isEqualTo(2L);
    }

    @Test
    void queriesResourceList() {
        assertThat(controller.projects(null, null, null, null)).hasSize(3);
        assertThat(controller.projects(null, "DRAFT", 0, 2)).hasSize(2);
    }

    @Test
    void changesStatus() {
        assertThat(controller.changeProjectStatus(1L, "ACTIVE").status()).isEqualTo("ACTIVE");
    }

    @Test
    void deletesResource() {
        assertThat(controller.deleteProject(1L)).isTrue();
        assertThatThrownBy(() -> controller.project(1L)).isInstanceOf(NotFoundException.class);
    }

}
