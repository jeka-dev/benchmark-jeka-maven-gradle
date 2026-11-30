package com.baeldung.sample.project;

import java.math.BigDecimal;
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

import static com.baeldung.sample.project.ProjectFixtures.NOW;
import static com.baeldung.sample.project.ProjectFixtures.validCreateRequest;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

class ProjectServiceTest {

    private ProjectService service;

    @BeforeEach
    void setUp() {
        service = ProjectFixtures.newService();
    }

    private void createThree() {
        for (int i = 1; i <= 3; i++) {
            service.create(validCreateRequest(i));
        }
    }

    @Test
    void createAssignsIdStatusAndTimestamps() {
        int i = 1;
        ProjectResponse created = service.create(validCreateRequest(i));
        assertThat(created.id()).isEqualTo(1L);
        assertThat(created.status()).isEqualTo("DRAFT");
        assertThat(created.nextStatuses()).containsExactly("ACTIVE", "CANCELLED");
        assertThat(created.createdAt()).isEqualTo(NOW);
        assertThat(created.updatedAt()).isEqualTo(NOW);
        assertThat(created.name()).isEqualTo("name " + i);
        assertThat(created.description()).isEqualTo("description " + i);
        assertThat(created.budget()).isEqualByComparingTo(new BigDecimal(i * 10 + ".50"));
        assertThat(created.startDate()).isEqualTo(LocalDate.of(2026, 3, 1).plusDays(i));
        assertThat(created.endDate()).isEqualTo(LocalDate.of(2026, 3, 1).plusDays(i));
        assertThat(created.confidential()).isEqualTo(i % 2 == 0);
    }

    @Test
    void createAppliesDefaultsForOptionalFields() {
        ProjectResponse created = service.create(ProjectFixtures.requiredOnlyCreateRequest(1));
        assertThat(created.description()).isNull();
        assertThat(created.endDate()).isNull();
        assertThat(created.confidential()).isEqualTo(false);
    }

    @Test
    void createRejectsInvalidRequest() {
        assertThatThrownBy(() -> service.create(new ProjectCreateRequest(null, null, null, null, null, null)))
                .isInstanceOfSatisfying(ValidationException.class, e -> assertThat(e.errors())
                        .extracting(FieldError::field)
                        .contains("name", "budget", "startDate"));
    }

    @Test
    void createRejectsDuplicateName() {
        service.create(validCreateRequest(1));
        assertThatThrownBy(() -> service.create(validCreateRequest(1)))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("already exists");
    }

    @Test
    void updateRejectsDuplicateName() {
        service.create(validCreateRequest(1));
        ProjectResponse second = service.create(validCreateRequest(2));
        int i = 1;
        ProjectUpdateRequest request = new ProjectUpdateRequest("name " + i, "updated description", new BigDecimal("99.99"), LocalDate.of(2027, 1, 1), LocalDate.of(2027, 1, 1), true);
        assertThatThrownBy(() -> service.update(second.id(), request)).isInstanceOf(ConflictException.class);
    }

    @Test
    void updateAcceptsOwnNameWithDifferentCase() {
        ProjectResponse created = service.create(validCreateRequest(1));
        ProjectUpdateRequest request = new ProjectUpdateRequest(created.name().toUpperCase(), null, null, null, null, null);
        assertThat(service.update(created.id(), request).name()).isEqualTo(created.name().toUpperCase());
    }

    @Test
    void getReturnsExistingResource() {
        ProjectResponse created = service.create(validCreateRequest(1));
        assertThat(service.get(created.id())).isEqualTo(created);
    }

    @Test
    void getRejectsUnknownId() {
        assertThatThrownBy(() -> service.get(404L))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Project 404 not found");
    }

    @Test
    void updateChangesProvidedFields() {
        ProjectResponse created = service.create(validCreateRequest(1));
        ProjectResponse updated = service.update(created.id(), ProjectFixtures.fullUpdateRequest());
        assertThat(updated.name()).isEqualTo("updated name");
        assertThat(updated.description()).isEqualTo("updated description");
        assertThat(updated.budget()).isEqualByComparingTo(new BigDecimal("99.99"));
        assertThat(updated.startDate()).isEqualTo(LocalDate.of(2027, 1, 1));
        assertThat(updated.endDate()).isEqualTo(LocalDate.of(2027, 1, 1));
        assertThat(updated.confidential()).isEqualTo(true);
        assertThat(updated.status()).isEqualTo(created.status());
    }

    @Test
    void updateWithEmptyRequestKeepsValues() {
        ProjectResponse created = service.create(validCreateRequest(1));
        ProjectResponse kept = service.update(created.id(), ProjectFixtures.emptyUpdateRequest());
        assertThat(kept.name()).isEqualTo(created.name());
        assertThat(kept.description()).isEqualTo(created.description());
        assertThat(kept.budget()).isEqualByComparingTo(created.budget());
        assertThat(kept.startDate()).isEqualTo(created.startDate());
        assertThat(kept.endDate()).isEqualTo(created.endDate());
        assertThat(kept.confidential()).isEqualTo(created.confidential());
    }

    @Test
    void updateRejectsUnknownId() {
        assertThatThrownBy(() -> service.update(404L, ProjectFixtures.fullUpdateRequest()))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void updateRejectsTerminalResource() {
        ProjectResponse created = service.create(validCreateRequest(1));
        service.changeStatus(created.id(), ProjectStatus.CANCELLED);
        assertThatThrownBy(() -> service.update(created.id(), ProjectFixtures.fullUpdateRequest()))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("can no longer be modified");
    }

    @Test
    void deleteRemovesResource() {
        ProjectResponse created = service.create(validCreateRequest(1));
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
        String text = ("name " + i).toUpperCase();
        Page<ProjectResponse> page = service.search(new ProjectSearchCriteria(text, null), PageRequest.defaults());
        assertThat(page.content()).extracting(ProjectResponse::id).containsExactly(2L);
        assertThat(service.search(new ProjectSearchCriteria("no-match-anywhere", null), PageRequest.defaults()).content())
                .isEmpty();
    }

    @Test
    void searchFiltersByStatus() {
        createThree();
        service.changeStatus(1L, ProjectStatus.ACTIVE);
        Page<ProjectResponse> page = service.search(ProjectSearchCriteria.of(null, "ACTIVE"), PageRequest.defaults());
        assertThat(page.content()).extracting(ProjectResponse::id).containsExactly(1L);
        assertThat(service.search(ProjectSearchCriteria.all(), PageRequest.defaults()).totalElements()).isEqualTo(3);
    }

    @Test
    void searchSortsByEveryField() {
        createThree();
        for (String field : ProjectService.sortableFields()) {
            for (String direction : List.of("asc", "desc")) {
                assertThat(service.search(ProjectSearchCriteria.all(), PageRequest.of(0, 10, field, direction)).content())
                        .hasSize(3);
            }
        }
        assertThat(service.search(ProjectSearchCriteria.all(), PageRequest.of(0, 10, "id", "desc")).content())
                .extracting(ProjectResponse::id).containsExactly(3L, 2L, 1L);
    }

    @Test
    void searchRejectsUnknownSortField() {
        assertThatThrownBy(() -> service.search(ProjectSearchCriteria.all(), PageRequest.of(0, 10, "unknown", null)))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void searchPaginates() {
        for (int i = 1; i <= 5; i++) {
            service.create(validCreateRequest(i));
        }
        Page<ProjectResponse> page = service.search(ProjectSearchCriteria.all(), PageRequest.of(1, 2, "id", "asc"));
        assertThat(page.content()).extracting(ProjectResponse::id).containsExactly(3L, 4L);
        assertThat(page.totalElements()).isEqualTo(5);
        assertThat(page.totalPages()).isEqualTo(3);
    }

    @Test
    void changeStatusFollowsAllowedTransitions() {
        ProjectResponse created = service.create(validCreateRequest(1));
        ProjectResponse changed = service.changeStatus(created.id(), ProjectStatus.ACTIVE);
        assertThat(changed.status()).isEqualTo("ACTIVE");
    }

    @Test
    void changeStatusRejectsForbiddenTransition() {
        ProjectResponse created = service.create(validCreateRequest(1));
        assertThatThrownBy(() -> service.changeStatus(created.id(), ProjectStatus.DRAFT))
                .isInstanceOf(ConflictException.class);
        assertThatThrownBy(() -> service.changeStatus(404L, ProjectStatus.ACTIVE))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void statisticsAggregatesResources() {
        createThree();
        service.changeStatus(1L, ProjectStatus.ACTIVE);
        ProjectStatistics statistics = service.statistics();
        assertThat(statistics.total()).isEqualTo(3);
        assertThat(statistics.byStatus()).containsEntry("DRAFT", 2L).containsEntry("ACTIVE", 1L);
        assertThat(statistics.budgetTotal()).isEqualByComparingTo(new BigDecimal("61.50"));
        assertThat(statistics.confidentialCount()).isEqualTo(1L);
    }

}
