package com.baeldung.sample.member;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.baeldung.sample.common.NotFoundException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MemberGraphQlControllerTest {

    private MemberService service;

    private MemberGraphQlController controller;

    @BeforeEach
    void setUp() {
        service = MemberFixtures.newService();
        controller = new MemberGraphQlController(service);
        for (int i = 1; i <= 3; i++) {
            service.create(MemberFixtures.validCreateRequest(i));
        }
    }

    @Test
    void queriesSingleResource() {
        assertThat(controller.member(2L).id()).isEqualTo(2L);
    }

    @Test
    void queriesResourceList() {
        assertThat(controller.members(null, null, null, null)).hasSize(3);
        assertThat(controller.members(null, "INVITED", 0, 2)).hasSize(2);
    }

    @Test
    void changesStatus() {
        assertThat(controller.changeMemberStatus(1L, "ACTIVE").status()).isEqualTo("ACTIVE");
    }

    @Test
    void deletesResource() {
        assertThat(controller.deleteMember(1L)).isTrue();
        assertThatThrownBy(() -> controller.member(1L)).isInstanceOf(NotFoundException.class);
    }

}
