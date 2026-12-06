package com.baeldung.sample.team;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.baeldung.sample.common.NotFoundException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TeamGraphQlControllerTest {

    private TeamService service;

    private TeamGraphQlController controller;

    @BeforeEach
    void setUp() {
        service = TeamFixtures.newService();
        controller = new TeamGraphQlController(service);
        for (int i = 1; i <= 3; i++) {
            service.create(TeamFixtures.validCreateRequest(i));
        }
    }

    @Test
    void queriesSingleResource() {
        assertThat(controller.team(2L).id()).isEqualTo(2L);
    }

    @Test
    void queriesResourceList() {
        assertThat(controller.teams(null, null, null, null)).hasSize(3);
        assertThat(controller.teams(null, "FORMING", 0, 2)).hasSize(2);
    }

    @Test
    void changesStatus() {
        assertThat(controller.changeTeamStatus(1L, "ACTIVE").status()).isEqualTo("ACTIVE");
    }

    @Test
    void deletesResource() {
        assertThat(controller.deleteTeam(1L)).isTrue();
        assertThatThrownBy(() -> controller.team(1L)).isInstanceOf(NotFoundException.class);
    }

}
