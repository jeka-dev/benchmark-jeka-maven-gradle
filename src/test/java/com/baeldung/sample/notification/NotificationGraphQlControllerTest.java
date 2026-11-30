package com.baeldung.sample.notification;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.baeldung.sample.common.NotFoundException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class NotificationGraphQlControllerTest {

    private NotificationService service;

    private NotificationGraphQlController controller;

    @BeforeEach
    void setUp() {
        service = NotificationFixtures.newService();
        controller = new NotificationGraphQlController(service);
        for (int i = 1; i <= 3; i++) {
            service.create(NotificationFixtures.validCreateRequest(i));
        }
    }

    @Test
    void queriesSingleResource() {
        assertThat(controller.notification(2L).id()).isEqualTo(2L);
    }

    @Test
    void queriesResourceList() {
        assertThat(controller.notifications(null, null, null, null)).hasSize(3);
        assertThat(controller.notifications(null, "PENDING", 0, 2)).hasSize(2);
    }

    @Test
    void changesStatus() {
        assertThat(controller.changeNotificationStatus(1L, "SENT").status()).isEqualTo("SENT");
    }

    @Test
    void deletesResource() {
        assertThat(controller.deleteNotification(1L)).isTrue();
        assertThatThrownBy(() -> controller.notification(1L)).isInstanceOf(NotFoundException.class);
    }

}
