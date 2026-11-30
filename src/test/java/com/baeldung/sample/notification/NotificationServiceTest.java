package com.baeldung.sample.notification;


import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.baeldung.sample.common.ConflictException;
import com.baeldung.sample.common.FieldError;
import com.baeldung.sample.common.NotFoundException;
import com.baeldung.sample.common.Page;
import com.baeldung.sample.common.PageRequest;
import com.baeldung.sample.common.ValidationException;

import static com.baeldung.sample.notification.NotificationFixtures.NOW;
import static com.baeldung.sample.notification.NotificationFixtures.validCreateRequest;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

class NotificationServiceTest {

    private NotificationService service;

    @BeforeEach
    void setUp() {
        service = NotificationFixtures.newService();
    }

    private void createThree() {
        for (int i = 1; i <= 3; i++) {
            service.create(validCreateRequest(i));
        }
    }

    @Test
    void createAssignsIdStatusAndTimestamps() {
        int i = 1;
        NotificationResponse created = service.create(validCreateRequest(i));
        assertThat(created.id()).isEqualTo(1L);
        assertThat(created.status()).isEqualTo("PENDING");
        assertThat(created.nextStatuses()).containsExactly("SENT", "FAILED");
        assertThat(created.createdAt()).isEqualTo(NOW);
        assertThat(created.updatedAt()).isEqualTo(NOW);
        assertThat(created.recipient()).isEqualTo("user" + i + "@example.com");
        assertThat(created.subject()).isEqualTo("subject " + i);
        assertThat(created.body()).isEqualTo("body " + i);
        assertThat(created.retries()).isEqualTo(0 + (i % 11));
        assertThat(created.urgent()).isEqualTo(i % 2 == 0);
    }

    @Test
    void createAppliesDefaultsForOptionalFields() {
        NotificationResponse created = service.create(NotificationFixtures.requiredOnlyCreateRequest(1));
        assertThat(created.body()).isNull();
        assertThat(created.retries()).isEqualTo(0);
        assertThat(created.urgent()).isEqualTo(false);
    }

    @Test
    void createRejectsInvalidRequest() {
        assertThatThrownBy(() -> service.create(new NotificationCreateRequest(null, null, null, null, null)))
                .isInstanceOfSatisfying(ValidationException.class, e -> assertThat(e.errors())
                        .extracting(FieldError::field)
                        .contains("recipient", "subject"));
    }

    @Test
    void getReturnsExistingResource() {
        NotificationResponse created = service.create(validCreateRequest(1));
        assertThat(service.get(created.id())).isEqualTo(created);
    }

    @Test
    void getRejectsUnknownId() {
        assertThatThrownBy(() -> service.get(404L))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Notification 404 not found");
    }

    @Test
    void updateChangesProvidedFields() {
        NotificationResponse created = service.create(validCreateRequest(1));
        NotificationResponse updated = service.update(created.id(), NotificationFixtures.fullUpdateRequest());
        assertThat(updated.recipient()).isEqualTo("updated@example.com");
        assertThat(updated.subject()).isEqualTo("updated subject");
        assertThat(updated.body()).isEqualTo("updated body");
        assertThat(updated.retries()).isEqualTo(0);
        assertThat(updated.urgent()).isEqualTo(true);
        assertThat(updated.status()).isEqualTo(created.status());
    }

    @Test
    void updateWithEmptyRequestKeepsValues() {
        NotificationResponse created = service.create(validCreateRequest(1));
        NotificationResponse kept = service.update(created.id(), NotificationFixtures.emptyUpdateRequest());
        assertThat(kept.recipient()).isEqualTo(created.recipient());
        assertThat(kept.subject()).isEqualTo(created.subject());
        assertThat(kept.body()).isEqualTo(created.body());
        assertThat(kept.retries()).isEqualTo(created.retries());
        assertThat(kept.urgent()).isEqualTo(created.urgent());
    }

    @Test
    void updateRejectsUnknownId() {
        assertThatThrownBy(() -> service.update(404L, NotificationFixtures.fullUpdateRequest()))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void updateRejectsTerminalResource() {
        NotificationResponse created = service.create(validCreateRequest(1));
        service.changeStatus(created.id(), NotificationStatus.SENT);
        service.changeStatus(created.id(), NotificationStatus.READ);
        assertThatThrownBy(() -> service.update(created.id(), NotificationFixtures.fullUpdateRequest()))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("can no longer be modified");
    }

    @Test
    void deleteRemovesResource() {
        NotificationResponse created = service.create(validCreateRequest(1));
        service.delete(created.id());
        assertThatThrownBy(() -> service.get(created.id())).isInstanceOf(NotFoundException.class);
    }

    @Test
    void deleteRejectsUnknownId() {
        assertThatThrownBy(() -> service.delete(404L)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void searchFiltersByText() {
        createThree();
        int i = 2;
        String text = ("user" + i + "@example.com").toUpperCase();
        Page<NotificationResponse> page = service.search(new NotificationSearchCriteria(text, null), PageRequest.defaults());
        assertThat(page.content()).extracting(NotificationResponse::id).containsExactly(2L);
        assertThat(service.search(new NotificationSearchCriteria("no-match-anywhere", null), PageRequest.defaults()).content())
                .isEmpty();
    }

    @Test
    void searchFiltersByStatus() {
        createThree();
        service.changeStatus(1L, NotificationStatus.SENT);
        Page<NotificationResponse> page = service.search(NotificationSearchCriteria.of(null, "SENT"), PageRequest.defaults());
        assertThat(page.content()).extracting(NotificationResponse::id).containsExactly(1L);
        assertThat(service.search(NotificationSearchCriteria.all(), PageRequest.defaults()).totalElements()).isEqualTo(3);
    }

    @Test
    void searchSortsByEveryField() {
        createThree();
        for (String field : NotificationService.sortableFields()) {
            for (String direction : List.of("asc", "desc")) {
                assertThat(service.search(NotificationSearchCriteria.all(), PageRequest.of(0, 10, field, direction)).content())
                        .hasSize(3);
            }
        }
        assertThat(service.search(NotificationSearchCriteria.all(), PageRequest.of(0, 10, "id", "desc")).content())
                .extracting(NotificationResponse::id).containsExactly(3L, 2L, 1L);
    }

    @Test
    void searchRejectsUnknownSortField() {
        assertThatThrownBy(() -> service.search(NotificationSearchCriteria.all(), PageRequest.of(0, 10, "unknown", null)))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void searchPaginates() {
        for (int i = 1; i <= 5; i++) {
            service.create(validCreateRequest(i));
        }
        Page<NotificationResponse> page = service.search(NotificationSearchCriteria.all(), PageRequest.of(1, 2, "id", "asc"));
        assertThat(page.content()).extracting(NotificationResponse::id).containsExactly(3L, 4L);
        assertThat(page.totalElements()).isEqualTo(5);
        assertThat(page.totalPages()).isEqualTo(3);
    }

    @Test
    void changeStatusFollowsAllowedTransitions() {
        NotificationResponse created = service.create(validCreateRequest(1));
        NotificationResponse changed = service.changeStatus(created.id(), NotificationStatus.SENT);
        assertThat(changed.status()).isEqualTo("SENT");
    }

    @Test
    void changeStatusRejectsForbiddenTransition() {
        NotificationResponse created = service.create(validCreateRequest(1));
        assertThatThrownBy(() -> service.changeStatus(created.id(), NotificationStatus.PENDING))
                .isInstanceOf(ConflictException.class);
        assertThatThrownBy(() -> service.changeStatus(404L, NotificationStatus.SENT))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void statisticsAggregatesResources() {
        createThree();
        service.changeStatus(1L, NotificationStatus.SENT);
        NotificationStatistics statistics = service.statistics();
        assertThat(statistics.total()).isEqualTo(3);
        assertThat(statistics.byStatus()).containsEntry("PENDING", 2L).containsEntry("SENT", 1L);
        assertThat(statistics.retriesTotal()).isEqualTo(6L);
        assertThat(statistics.retriesAverage()).isCloseTo(2.0, within(0.001));
        assertThat(statistics.urgentCount()).isEqualTo(1L);
    }

}
