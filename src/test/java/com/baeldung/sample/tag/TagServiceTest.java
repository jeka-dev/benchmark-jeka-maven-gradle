package com.baeldung.sample.tag;


import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.baeldung.sample.common.ConflictException;
import com.baeldung.sample.common.FieldError;
import com.baeldung.sample.common.NotFoundException;
import com.baeldung.sample.common.Page;
import com.baeldung.sample.common.PageRequest;
import com.baeldung.sample.common.ValidationException;

import static com.baeldung.sample.tag.TagFixtures.NOW;
import static com.baeldung.sample.tag.TagFixtures.validCreateRequest;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

class TagServiceTest {

    private TagService service;

    @BeforeEach
    void setUp() {
        service = TagFixtures.newService();
    }

    private void createThree() {
        for (int i = 1; i <= 3; i++) {
            service.create(validCreateRequest(i));
        }
    }

    @Test
    void createAssignsIdStatusAndTimestamps() {
        int i = 1;
        TagResponse created = service.create(validCreateRequest(i));
        assertThat(created.id()).isEqualTo(1L);
        assertThat(created.status()).isEqualTo("ACTIVE");
        assertThat(created.nextStatuses()).containsExactly("DEPRECATED");
        assertThat(created.createdAt()).isEqualTo(NOW);
        assertThat(created.updatedAt()).isEqualTo(NOW);
        assertThat(created.label()).isEqualTo("label " + i);
        assertThat(created.color()).isEqualTo("#%06d".formatted(i));
        assertThat(created.usageCount()).isEqualTo((long) (0 + i));
    }

    @Test
    void createAppliesDefaultsForOptionalFields() {
        TagResponse created = service.create(TagFixtures.requiredOnlyCreateRequest(1));
        assertThat(created.usageCount()).isEqualTo(0L);
    }

    @Test
    void createRejectsInvalidRequest() {
        assertThatThrownBy(() -> service.create(new TagCreateRequest(null, null, null)))
                .isInstanceOfSatisfying(ValidationException.class, e -> assertThat(e.errors())
                        .extracting(FieldError::field)
                        .contains("label", "color"));
    }

    @Test
    void createRejectsDuplicateLabel() {
        service.create(validCreateRequest(1));
        assertThatThrownBy(() -> service.create(validCreateRequest(1)))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("already exists");
    }

    @Test
    void updateRejectsDuplicateLabel() {
        service.create(validCreateRequest(1));
        TagResponse second = service.create(validCreateRequest(2));
        int i = 1;
        TagUpdateRequest request = new TagUpdateRequest("label " + i, "#ffffff", 0L);
        assertThatThrownBy(() -> service.update(second.id(), request)).isInstanceOf(ConflictException.class);
    }

    @Test
    void updateAcceptsOwnLabelWithDifferentCase() {
        TagResponse created = service.create(validCreateRequest(1));
        TagUpdateRequest request = new TagUpdateRequest(created.label().toUpperCase(), null, null);
        assertThat(service.update(created.id(), request).label()).isEqualTo(created.label().toUpperCase());
    }

    @Test
    void getReturnsExistingResource() {
        TagResponse created = service.create(validCreateRequest(1));
        assertThat(service.get(created.id())).isEqualTo(created);
    }

    @Test
    void getRejectsUnknownId() {
        assertThatThrownBy(() -> service.get(404L))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Tag 404 not found");
    }

    @Test
    void updateChangesProvidedFields() {
        TagResponse created = service.create(validCreateRequest(1));
        TagResponse updated = service.update(created.id(), TagFixtures.fullUpdateRequest());
        assertThat(updated.label()).isEqualTo("updated label");
        assertThat(updated.color()).isEqualTo("#ffffff");
        assertThat(updated.usageCount()).isEqualTo(0L);
        assertThat(updated.status()).isEqualTo(created.status());
    }

    @Test
    void updateWithEmptyRequestKeepsValues() {
        TagResponse created = service.create(validCreateRequest(1));
        TagResponse kept = service.update(created.id(), TagFixtures.emptyUpdateRequest());
        assertThat(kept.label()).isEqualTo(created.label());
        assertThat(kept.color()).isEqualTo(created.color());
        assertThat(kept.usageCount()).isEqualTo(created.usageCount());
    }

    @Test
    void updateRejectsUnknownId() {
        assertThatThrownBy(() -> service.update(404L, TagFixtures.fullUpdateRequest()))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void updateRejectsTerminalResource() {
        TagResponse created = service.create(validCreateRequest(1));
        service.changeStatus(created.id(), TagStatus.DEPRECATED);
        service.changeStatus(created.id(), TagStatus.REMOVED);
        assertThatThrownBy(() -> service.update(created.id(), TagFixtures.fullUpdateRequest()))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("can no longer be modified");
    }

    @Test
    void deleteRemovesResource() {
        TagResponse created = service.create(validCreateRequest(1));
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
        String text = ("label " + i).toUpperCase();
        Page<TagResponse> page = service.search(new TagSearchCriteria(text, null), PageRequest.defaults());
        assertThat(page.content()).extracting(TagResponse::id).containsExactly(2L);
        assertThat(service.search(new TagSearchCriteria("no-match-anywhere", null), PageRequest.defaults()).content())
                .isEmpty();
    }

    @Test
    void searchFiltersByStatus() {
        createThree();
        service.changeStatus(1L, TagStatus.DEPRECATED);
        Page<TagResponse> page = service.search(TagSearchCriteria.of(null, "DEPRECATED"), PageRequest.defaults());
        assertThat(page.content()).extracting(TagResponse::id).containsExactly(1L);
        assertThat(service.search(TagSearchCriteria.all(), PageRequest.defaults()).totalElements()).isEqualTo(3);
    }

    @Test
    void searchSortsByEveryField() {
        createThree();
        for (String field : TagService.sortableFields()) {
            for (String direction : List.of("asc", "desc")) {
                assertThat(service.search(TagSearchCriteria.all(), PageRequest.of(0, 10, field, direction)).content())
                        .hasSize(3);
            }
        }
        assertThat(service.search(TagSearchCriteria.all(), PageRequest.of(0, 10, "id", "desc")).content())
                .extracting(TagResponse::id).containsExactly(3L, 2L, 1L);
    }

    @Test
    void searchRejectsUnknownSortField() {
        assertThatThrownBy(() -> service.search(TagSearchCriteria.all(), PageRequest.of(0, 10, "unknown", null)))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void searchPaginates() {
        for (int i = 1; i <= 5; i++) {
            service.create(validCreateRequest(i));
        }
        Page<TagResponse> page = service.search(TagSearchCriteria.all(), PageRequest.of(1, 2, "id", "asc"));
        assertThat(page.content()).extracting(TagResponse::id).containsExactly(3L, 4L);
        assertThat(page.totalElements()).isEqualTo(5);
        assertThat(page.totalPages()).isEqualTo(3);
    }

    @Test
    void changeStatusFollowsAllowedTransitions() {
        TagResponse created = service.create(validCreateRequest(1));
        TagResponse changed = service.changeStatus(created.id(), TagStatus.DEPRECATED);
        assertThat(changed.status()).isEqualTo("DEPRECATED");
    }

    @Test
    void changeStatusRejectsForbiddenTransition() {
        TagResponse created = service.create(validCreateRequest(1));
        assertThatThrownBy(() -> service.changeStatus(created.id(), TagStatus.ACTIVE))
                .isInstanceOf(ConflictException.class);
        assertThatThrownBy(() -> service.changeStatus(404L, TagStatus.DEPRECATED))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void statisticsAggregatesResources() {
        createThree();
        service.changeStatus(1L, TagStatus.DEPRECATED);
        TagStatistics statistics = service.statistics();
        assertThat(statistics.total()).isEqualTo(3);
        assertThat(statistics.byStatus()).containsEntry("ACTIVE", 2L).containsEntry("DEPRECATED", 1L);
        assertThat(statistics.usageCountTotal()).isEqualTo(6L);
        assertThat(statistics.usageCountAverage()).isCloseTo(2.0, within(0.001));
    }

}
