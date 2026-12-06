package com.baeldung.sample.comment;


import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.baeldung.sample.common.ConflictException;
import com.baeldung.sample.common.FieldError;
import com.baeldung.sample.common.NotFoundException;
import com.baeldung.sample.common.Page;
import com.baeldung.sample.common.PageRequest;
import com.baeldung.sample.common.ValidationException;

import static com.baeldung.sample.comment.CommentFixtures.NOW;
import static com.baeldung.sample.comment.CommentFixtures.validCreateRequest;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

class CommentServiceTest {

    private CommentService service;

    @BeforeEach
    void setUp() {
        service = CommentFixtures.newService();
    }

    private void createThree() {
        for (int i = 1; i <= 3; i++) {
            service.create(validCreateRequest(i));
        }
    }

    @Test
    void createAssignsIdStatusAndTimestamps() {
        int i = 1;
        CommentResponse created = service.create(validCreateRequest(i));
        assertThat(created.id()).isEqualTo(1L);
        assertThat(created.status()).isEqualTo("PUBLISHED");
        assertThat(created.nextStatuses()).containsExactly("HIDDEN", "DELETED");
        assertThat(created.createdAt()).isEqualTo(NOW);
        assertThat(created.updatedAt()).isEqualTo(NOW);
        assertThat(created.author()).isEqualTo("author " + i);
        assertThat(created.content()).isEqualTo("content " + i);
        assertThat(created.likes()).isEqualTo(0 + i);
        assertThat(created.edited()).isEqualTo(i % 2 == 0);
    }

    @Test
    void createAppliesDefaultsForOptionalFields() {
        CommentResponse created = service.create(CommentFixtures.requiredOnlyCreateRequest(1));
        assertThat(created.likes()).isEqualTo(0);
        assertThat(created.edited()).isEqualTo(false);
    }

    @Test
    void createRejectsInvalidRequest() {
        assertThatThrownBy(() -> service.create(new CommentCreateRequest(null, null, null, null)))
                .isInstanceOfSatisfying(ValidationException.class, e -> assertThat(e.errors())
                        .extracting(FieldError::field)
                        .contains("author", "content"));
    }

    @Test
    void getReturnsExistingResource() {
        CommentResponse created = service.create(validCreateRequest(1));
        assertThat(service.get(created.id())).isEqualTo(created);
    }

    @Test
    void getRejectsUnknownId() {
        assertThatThrownBy(() -> service.get(404L))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Comment 404 not found");
    }

    @Test
    void updateChangesProvidedFields() {
        CommentResponse created = service.create(validCreateRequest(1));
        CommentResponse updated = service.update(created.id(), CommentFixtures.fullUpdateRequest());
        assertThat(updated.author()).isEqualTo("updated author");
        assertThat(updated.content()).isEqualTo("updated content");
        assertThat(updated.likes()).isEqualTo(0);
        assertThat(updated.edited()).isEqualTo(true);
        assertThat(updated.status()).isEqualTo(created.status());
    }

    @Test
    void updateWithEmptyRequestKeepsValues() {
        CommentResponse created = service.create(validCreateRequest(1));
        CommentResponse kept = service.update(created.id(), CommentFixtures.emptyUpdateRequest());
        assertThat(kept.author()).isEqualTo(created.author());
        assertThat(kept.content()).isEqualTo(created.content());
        assertThat(kept.likes()).isEqualTo(created.likes());
        assertThat(kept.edited()).isEqualTo(created.edited());
    }

    @Test
    void updateRejectsUnknownId() {
        assertThatThrownBy(() -> service.update(404L, CommentFixtures.fullUpdateRequest()))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void updateRejectsTerminalResource() {
        CommentResponse created = service.create(validCreateRequest(1));
        service.changeStatus(created.id(), CommentStatus.DELETED);
        assertThatThrownBy(() -> service.update(created.id(), CommentFixtures.fullUpdateRequest()))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("can no longer be modified");
    }

    @Test
    void deleteRemovesResource() {
        CommentResponse created = service.create(validCreateRequest(1));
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
        String text = ("author " + i).toUpperCase();
        Page<CommentResponse> page = service.search(new CommentSearchCriteria(text, null), PageRequest.defaults());
        assertThat(page.content()).extracting(CommentResponse::id).containsExactly(2L);
        assertThat(service.search(new CommentSearchCriteria("no-match-anywhere", null), PageRequest.defaults()).content())
                .isEmpty();
    }

    @Test
    void searchFiltersByStatus() {
        createThree();
        service.changeStatus(1L, CommentStatus.HIDDEN);
        Page<CommentResponse> page = service.search(CommentSearchCriteria.of(null, "HIDDEN"), PageRequest.defaults());
        assertThat(page.content()).extracting(CommentResponse::id).containsExactly(1L);
        assertThat(service.search(CommentSearchCriteria.all(), PageRequest.defaults()).totalElements()).isEqualTo(3);
    }

    @Test
    void searchSortsByEveryField() {
        createThree();
        for (String field : CommentService.sortableFields()) {
            for (String direction : List.of("asc", "desc")) {
                assertThat(service.search(CommentSearchCriteria.all(), PageRequest.of(0, 10, field, direction)).content())
                        .hasSize(3);
            }
        }
        assertThat(service.search(CommentSearchCriteria.all(), PageRequest.of(0, 10, "id", "desc")).content())
                .extracting(CommentResponse::id).containsExactly(3L, 2L, 1L);
    }

    @Test
    void searchRejectsUnknownSortField() {
        assertThatThrownBy(() -> service.search(CommentSearchCriteria.all(), PageRequest.of(0, 10, "unknown", null)))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void searchPaginates() {
        for (int i = 1; i <= 5; i++) {
            service.create(validCreateRequest(i));
        }
        Page<CommentResponse> page = service.search(CommentSearchCriteria.all(), PageRequest.of(1, 2, "id", "asc"));
        assertThat(page.content()).extracting(CommentResponse::id).containsExactly(3L, 4L);
        assertThat(page.totalElements()).isEqualTo(5);
        assertThat(page.totalPages()).isEqualTo(3);
    }

    @Test
    void changeStatusFollowsAllowedTransitions() {
        CommentResponse created = service.create(validCreateRequest(1));
        CommentResponse changed = service.changeStatus(created.id(), CommentStatus.HIDDEN);
        assertThat(changed.status()).isEqualTo("HIDDEN");
    }

    @Test
    void changeStatusRejectsForbiddenTransition() {
        CommentResponse created = service.create(validCreateRequest(1));
        assertThatThrownBy(() -> service.changeStatus(created.id(), CommentStatus.PUBLISHED))
                .isInstanceOf(ConflictException.class);
        assertThatThrownBy(() -> service.changeStatus(404L, CommentStatus.HIDDEN))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void statisticsAggregatesResources() {
        createThree();
        service.changeStatus(1L, CommentStatus.HIDDEN);
        CommentStatistics statistics = service.statistics();
        assertThat(statistics.total()).isEqualTo(3);
        assertThat(statistics.byStatus()).containsEntry("PUBLISHED", 2L).containsEntry("HIDDEN", 1L);
        assertThat(statistics.likesTotal()).isEqualTo(6L);
        assertThat(statistics.likesAverage()).isCloseTo(2.0, within(0.001));
        assertThat(statistics.editedCount()).isEqualTo(1L);
    }

}
