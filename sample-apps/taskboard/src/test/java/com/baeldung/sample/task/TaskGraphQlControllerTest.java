package com.baeldung.sample.task;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.baeldung.sample.common.NotFoundException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TaskGraphQlControllerTest {

    private TaskService service;

    private TaskGraphQlController controller;

    @BeforeEach
    void setUp() {
        service = TaskFixtures.newService();
        controller = new TaskGraphQlController(service);
        for (int i = 1; i <= 3; i++) {
            service.create(TaskFixtures.validCreateRequest(i));
        }
    }

    @Test
    void queriesSingleResource() {
        assertThat(controller.task(2L).id()).isEqualTo(2L);
    }

    @Test
    void queriesResourceList() {
        assertThat(controller.tasks(null, null, null, null)).hasSize(3);
        assertThat(controller.tasks(null, "TODO", 0, 2)).hasSize(2);
    }

    @Test
    void changesStatus() {
        assertThat(controller.changeTaskStatus(1L, "IN_PROGRESS").status()).isEqualTo("IN_PROGRESS");
    }

    @Test
    void deletesResource() {
        assertThat(controller.deleteTask(1L)).isTrue();
        assertThatThrownBy(() -> controller.task(1L)).isInstanceOf(NotFoundException.class);
    }

}
