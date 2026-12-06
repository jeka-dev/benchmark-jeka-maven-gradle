package com.baeldung.sample.milestone;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.baeldung.sample.common.ConflictException;
import com.baeldung.sample.common.FieldError;
import com.baeldung.sample.common.NotFoundException;
import com.baeldung.sample.common.Page;
import com.baeldung.sample.common.PageRequest;
import com.baeldung.sample.common.ValidationException;

import static com.baeldung.sample.milestone.MilestoneFixtures.NOW;
import static com.baeldung.sample.milestone.MilestoneFixtures.validCreateRequest;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

class MilestoneServiceTest {

    private MilestoneService service;

    @BeforeEach
    void setUp() {
        service = MilestoneFixtures.newService();
    }

    private void createThree() {
        for (int i = 1; i <= 3; i++) {
            service.create(validCreateRequest(i));
        }
    }

    @Test
    void createAssignsIdStatusAndTimestamps() {
        int i = 1;
        MilestoneResponse created = service.create(validCreateRequest(i));
        assertThat(created.id()).isEqualTo(1L);
        assertThat(created.status()).isEqualTo("PLANNED");
        assertThat(created.nextStatuses()).containsExactly("IN_PROGRESS", "DROPPED");
        assertThat(created.createdAt()).isEqualTo(NOW);
        assertThat(created.updatedAt()).isEqualTo(NOW);
        assertThat(created.title()).isEqualTo("title " + i);
        assertThat(created.description()).isEqualTo("description " + i);
        assertThat(created.targetDate()).isEqualTo(LocalDate.of(2026, 3, 1).plusDays(i));
        assertThat(created.progress()).isEqualTo(0 + (i % 101));
        assertThat(created.critical()).isEqualTo(i % 2 == 0);
    }

    @Test
    void createAppliesDefaultsForOptionalFields() {
        MilestoneResponse created = service.create(MilestoneFixtures.requiredOnlyCreateRequest(1));
        assertThat(created.description()).isNull();
        assertThat(created.progress()).isEqualTo(0);
        assertThat(created.critical()).isEqualTo(false);
    }

    @Test
    void createRejectsInvalidRequest() {
        assertThatThrownBy(() -> service.create(new MilestoneCreateRequest(null, null, null, null, null)))
                .isInstanceOfSatisfying(ValidationException.class, e -> assertThat(e.errors())
                        .extracting(FieldError::field)
                        .contains("title", "targetDate"));
    }

    @Test
    void getReturnsExistingResource() {
        MilestoneResponse created = service.create(validCreateRequest(1));
        assertThat(service.get(created.id())).isEqualTo(created);
    }

    @Test
    void getRejectsUnknownId() {
        assertThatThrownBy(() -> service.get(404L))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Milestone 404 not found");
    }

    @Test
    void updateChangesProvidedFields() {
        MilestoneResponse created = service.create(validCreateRequest(1));
        MilestoneResponse updated = service.update(created.id(), MilestoneFixtures.fullUpdateRequest());
        assertThat(updated.title()).isEqualTo("updated title");
        assertThat(updated.description()).isEqualTo("updated description");
        assertThat(updated.targetDate()).isEqualTo(LocalDate.of(2027, 1, 1));
        assertThat(updated.progress()).isEqualTo(0);
        assertThat(updated.critical()).isEqualTo(true);
        assertThat(updated.status()).isEqualTo(created.status());
    }

    @Test
    void updateWithEmptyRequestKeepsValues() {
        MilestoneResponse created = service.create(validCreateRequest(1));
        MilestoneResponse kept = service.update(created.id(), MilestoneFixtures.emptyUpdateRequest());
        assertThat(kept.title()).isEqualTo(created.title());
        assertThat(kept.description()).isEqualTo(created.description());
        assertThat(kept.targetDate()).isEqualTo(created.targetDate());
        assertThat(kept.progress()).isEqualTo(created.progress());
        assertThat(kept.critical()).isEqualTo(created.critical());
    }

    @Test
    void updateRejectsUnknownId() {
        assertThatThrownBy(() -> service.update(404L, MilestoneFixtures.fullUpdateRequest()))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void updateRejectsTerminalResource() {
        MilestoneResponse created = service.create(validCreateRequest(1));
        service.changeStatus(created.id(), MilestoneStatus.DROPPED);
        assertThatThrownBy(() -> service.update(created.id(), MilestoneFixtures.fullUpdateRequest()))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("can no longer be modified");
    }

    @Test
    void deleteRemovesResource() {
        MilestoneResponse created = service.create(validCreateRequest(1));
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
        String text = ("title " + i).toUpperCase();
        Page<MilestoneResponse> page = service.search(new MilestoneSearchCriteria(text, null), PageRequest.defaults());
        assertThat(page.content()).extracting(MilestoneResponse::id).containsExactly(2L);
        assertThat(service.search(new MilestoneSearchCriteria("no-match-anywhere", null), PageRequest.defaults()).content())
                .isEmpty();
    }

    @Test
    void searchFiltersByStatus() {
        createThree();
        service.changeStatus(1L, MilestoneStatus.IN_PROGRESS);
        Page<MilestoneResponse> page = service.search(MilestoneSearchCriteria.of(null, "IN_PROGRESS"), PageRequest.defaults());
        assertThat(page.content()).extracting(MilestoneResponse::id).containsExactly(1L);
        assertThat(service.search(MilestoneSearchCriteria.all(), PageRequest.defaults()).totalElements()).isEqualTo(3);
    }

    @Test
    void searchSortsByEveryField() {
        createThree();
        for (String field : MilestoneService.sortableFields()) {
            for (String direction : List.of("asc", "desc")) {
                assertThat(service.search(MilestoneSearchCriteria.all(), PageRequest.of(0, 10, field, direction)).content())
                        .hasSize(3);
            }
        }
        assertThat(service.search(MilestoneSearchCriteria.all(), PageRequest.of(0, 10, "id", "desc")).content())
                .extracting(MilestoneResponse::id).containsExactly(3L, 2L, 1L);
    }

    @Test
    void searchRejectsUnknownSortField() {
        assertThatThrownBy(() -> service.search(MilestoneSearchCriteria.all(), PageRequest.of(0, 10, "unknown", null)))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void searchPaginates() {
        for (int i = 1; i <= 5; i++) {
            service.create(validCreateRequest(i));
        }
        Page<MilestoneResponse> page = service.search(MilestoneSearchCriteria.all(), PageRequest.of(1, 2, "id", "asc"));
        assertThat(page.content()).extracting(MilestoneResponse::id).containsExactly(3L, 4L);
        assertThat(page.totalElements()).isEqualTo(5);
        assertThat(page.totalPages()).isEqualTo(3);
    }

    @Test
    void changeStatusFollowsAllowedTransitions() {
        MilestoneResponse created = service.create(validCreateRequest(1));
        MilestoneResponse changed = service.changeStatus(created.id(), MilestoneStatus.IN_PROGRESS);
        assertThat(changed.status()).isEqualTo("IN_PROGRESS");
    }

    @Test
    void changeStatusRejectsForbiddenTransition() {
        MilestoneResponse created = service.create(validCreateRequest(1));
        assertThatThrownBy(() -> service.changeStatus(created.id(), MilestoneStatus.PLANNED))
                .isInstanceOf(ConflictException.class);
        assertThatThrownBy(() -> service.changeStatus(404L, MilestoneStatus.IN_PROGRESS))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void statisticsAggregatesResources() {
        createThree();
        service.changeStatus(1L, MilestoneStatus.IN_PROGRESS);
        MilestoneStatistics statistics = service.statistics();
        assertThat(statistics.total()).isEqualTo(3);
        assertThat(statistics.byStatus()).containsEntry("PLANNED", 2L).containsEntry("IN_PROGRESS", 1L);
        assertThat(statistics.progressTotal()).isEqualTo(6L);
        assertThat(statistics.progressAverage()).isCloseTo(2.0, within(0.001));
        assertThat(statistics.criticalCount()).isEqualTo(1L);
    }

}
