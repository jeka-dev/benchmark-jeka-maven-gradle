package com.baeldung.sample.task;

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

import static com.baeldung.sample.task.TaskFixtures.NOW;
import static com.baeldung.sample.task.TaskFixtures.validCreateRequest;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

class TaskServiceTest {

    private TaskService service;

    @BeforeEach
    void setUp() {
        service = TaskFixtures.newService();
    }

    private void createThree() {
        for (int i = 1; i <= 3; i++) {
            service.create(validCreateRequest(i));
        }
    }

    @Test
    void createAssignsIdStatusAndTimestamps() {
        int i = 1;
        TaskResponse created = service.create(validCreateRequest(i));
        assertThat(created.id()).isEqualTo(1L);
        assertThat(created.status()).isEqualTo("TODO");
        assertThat(created.nextStatuses()).containsExactly("IN_PROGRESS", "CANCELLED");
        assertThat(created.createdAt()).isEqualTo(NOW);
        assertThat(created.updatedAt()).isEqualTo(NOW);
        assertThat(created.title()).isEqualTo("title " + i);
        assertThat(created.description()).isEqualTo("description " + i);
        assertThat(created.priority()).isEqualTo(1 + (i % 5));
        assertThat(created.estimatedHours()).isEqualTo(0 + (i % 501));
        assertThat(created.dueDate()).isEqualTo(LocalDate.of(2026, 3, 1).plusDays(i));
        assertThat(created.flagged()).isEqualTo(i % 2 == 0);
    }

    @Test
    void createAppliesDefaultsForOptionalFields() {
        TaskResponse created = service.create(TaskFixtures.requiredOnlyCreateRequest(1));
        assertThat(created.description()).isNull();
        assertThat(created.estimatedHours()).isEqualTo(0);
        assertThat(created.dueDate()).isNull();
        assertThat(created.flagged()).isEqualTo(false);
    }

    @Test
    void createRejectsInvalidRequest() {
        assertThatThrownBy(() -> service.create(new TaskCreateRequest(null, null, null, null, null, null)))
                .isInstanceOfSatisfying(ValidationException.class, e -> assertThat(e.errors())
                        .extracting(FieldError::field)
                        .contains("title", "priority"));
    }

    @Test
    void getReturnsExistingResource() {
        TaskResponse created = service.create(validCreateRequest(1));
        assertThat(service.get(created.id())).isEqualTo(created);
    }

    @Test
    void getRejectsUnknownId() {
        assertThatThrownBy(() -> service.get(404L))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Task 404 not found");
    }

    @Test
    void updateChangesProvidedFields() {
        TaskResponse created = service.create(validCreateRequest(1));
        TaskResponse updated = service.update(created.id(), TaskFixtures.fullUpdateRequest());
        assertThat(updated.title()).isEqualTo("updated title");
        assertThat(updated.description()).isEqualTo("updated description");
        assertThat(updated.priority()).isEqualTo(1);
        assertThat(updated.estimatedHours()).isEqualTo(0);
        assertThat(updated.dueDate()).isEqualTo(LocalDate.of(2027, 1, 1));
        assertThat(updated.flagged()).isEqualTo(true);
        assertThat(updated.status()).isEqualTo(created.status());
    }

    @Test
    void updateWithEmptyRequestKeepsValues() {
        TaskResponse created = service.create(validCreateRequest(1));
        TaskResponse kept = service.update(created.id(), TaskFixtures.emptyUpdateRequest());
        assertThat(kept.title()).isEqualTo(created.title());
        assertThat(kept.description()).isEqualTo(created.description());
        assertThat(kept.priority()).isEqualTo(created.priority());
        assertThat(kept.estimatedHours()).isEqualTo(created.estimatedHours());
        assertThat(kept.dueDate()).isEqualTo(created.dueDate());
        assertThat(kept.flagged()).isEqualTo(created.flagged());
    }

    @Test
    void updateRejectsUnknownId() {
        assertThatThrownBy(() -> service.update(404L, TaskFixtures.fullUpdateRequest()))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void updateRejectsTerminalResource() {
        TaskResponse created = service.create(validCreateRequest(1));
        service.changeStatus(created.id(), TaskStatus.CANCELLED);
        service.changeStatus(created.id(), TaskStatus.ARCHIVED);
        assertThatThrownBy(() -> service.update(created.id(), TaskFixtures.fullUpdateRequest()))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("can no longer be modified");
    }

    @Test
    void deleteRemovesResource() {
        TaskResponse created = service.create(validCreateRequest(1));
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
        Page<TaskResponse> page = service.search(new TaskSearchCriteria(text, null), PageRequest.defaults());
        assertThat(page.content()).extracting(TaskResponse::id).containsExactly(2L);
        assertThat(service.search(new TaskSearchCriteria("no-match-anywhere", null), PageRequest.defaults()).content())
                .isEmpty();
    }

    @Test
    void searchFiltersByStatus() {
        createThree();
        service.changeStatus(1L, TaskStatus.IN_PROGRESS);
        Page<TaskResponse> page = service.search(TaskSearchCriteria.of(null, "IN_PROGRESS"), PageRequest.defaults());
        assertThat(page.content()).extracting(TaskResponse::id).containsExactly(1L);
        assertThat(service.search(TaskSearchCriteria.all(), PageRequest.defaults()).totalElements()).isEqualTo(3);
    }

    @Test
    void searchSortsByEveryField() {
        createThree();
        for (String field : TaskService.sortableFields()) {
            for (String direction : List.of("asc", "desc")) {
                assertThat(service.search(TaskSearchCriteria.all(), PageRequest.of(0, 10, field, direction)).content())
                        .hasSize(3);
            }
        }
        assertThat(service.search(TaskSearchCriteria.all(), PageRequest.of(0, 10, "id", "desc")).content())
                .extracting(TaskResponse::id).containsExactly(3L, 2L, 1L);
    }

    @Test
    void searchRejectsUnknownSortField() {
        assertThatThrownBy(() -> service.search(TaskSearchCriteria.all(), PageRequest.of(0, 10, "unknown", null)))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void searchPaginates() {
        for (int i = 1; i <= 5; i++) {
            service.create(validCreateRequest(i));
        }
        Page<TaskResponse> page = service.search(TaskSearchCriteria.all(), PageRequest.of(1, 2, "id", "asc"));
        assertThat(page.content()).extracting(TaskResponse::id).containsExactly(3L, 4L);
        assertThat(page.totalElements()).isEqualTo(5);
        assertThat(page.totalPages()).isEqualTo(3);
    }

    @Test
    void changeStatusFollowsAllowedTransitions() {
        TaskResponse created = service.create(validCreateRequest(1));
        TaskResponse changed = service.changeStatus(created.id(), TaskStatus.IN_PROGRESS);
        assertThat(changed.status()).isEqualTo("IN_PROGRESS");
    }

    @Test
    void changeStatusRejectsForbiddenTransition() {
        TaskResponse created = service.create(validCreateRequest(1));
        assertThatThrownBy(() -> service.changeStatus(created.id(), TaskStatus.TODO))
                .isInstanceOf(ConflictException.class);
        assertThatThrownBy(() -> service.changeStatus(404L, TaskStatus.IN_PROGRESS))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void statisticsAggregatesResources() {
        createThree();
        service.changeStatus(1L, TaskStatus.IN_PROGRESS);
        TaskStatistics statistics = service.statistics();
        assertThat(statistics.total()).isEqualTo(3);
        assertThat(statistics.byStatus()).containsEntry("TODO", 2L).containsEntry("IN_PROGRESS", 1L);
        assertThat(statistics.priorityTotal()).isEqualTo(9L);
        assertThat(statistics.priorityAverage()).isCloseTo(3.0, within(0.001));
        assertThat(statistics.estimatedHoursTotal()).isEqualTo(6L);
        assertThat(statistics.estimatedHoursAverage()).isCloseTo(2.0, within(0.001));
        assertThat(statistics.flaggedCount()).isEqualTo(1L);
    }

}
