package com.baeldung.sample.milestone;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.baeldung.sample.common.NotFoundException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MilestoneGraphQlControllerTest {

    private MilestoneService service;

    private MilestoneGraphQlController controller;

    @BeforeEach
    void setUp() {
        service = MilestoneFixtures.newService();
        controller = new MilestoneGraphQlController(service);
        for (int i = 1; i <= 3; i++) {
            service.create(MilestoneFixtures.validCreateRequest(i));
        }
    }

    @Test
    void queriesSingleResource() {
        assertThat(controller.milestone(2L).id()).isEqualTo(2L);
    }

    @Test
    void queriesResourceList() {
        assertThat(controller.milestones(null, null, null, null)).hasSize(3);
        assertThat(controller.milestones(null, "PLANNED", 0, 2)).hasSize(2);
    }

    @Test
    void changesStatus() {
        assertThat(controller.changeMilestoneStatus(1L, "IN_PROGRESS").status()).isEqualTo("IN_PROGRESS");
    }

    @Test
    void deletesResource() {
        assertThat(controller.deleteMilestone(1L)).isTrue();
        assertThatThrownBy(() -> controller.milestone(1L)).isInstanceOf(NotFoundException.class);
    }

}
