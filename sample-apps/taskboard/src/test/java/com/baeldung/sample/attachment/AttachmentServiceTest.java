package com.baeldung.sample.attachment;


import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.baeldung.sample.common.ConflictException;
import com.baeldung.sample.common.FieldError;
import com.baeldung.sample.common.NotFoundException;
import com.baeldung.sample.common.Page;
import com.baeldung.sample.common.PageRequest;
import com.baeldung.sample.common.ValidationException;

import static com.baeldung.sample.attachment.AttachmentFixtures.NOW;
import static com.baeldung.sample.attachment.AttachmentFixtures.validCreateRequest;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

class AttachmentServiceTest {

    private AttachmentService service;

    @BeforeEach
    void setUp() {
        service = AttachmentFixtures.newService();
    }

    private void createThree() {
        for (int i = 1; i <= 3; i++) {
            service.create(validCreateRequest(i));
        }
    }

    @Test
    void createAssignsIdStatusAndTimestamps() {
        int i = 1;
        AttachmentResponse created = service.create(validCreateRequest(i));
        assertThat(created.id()).isEqualTo(1L);
        assertThat(created.status()).isEqualTo("UPLOADING");
        assertThat(created.nextStatuses()).containsExactly("AVAILABLE", "FAILED");
        assertThat(created.createdAt()).isEqualTo(NOW);
        assertThat(created.updatedAt()).isEqualTo(NOW);
        assertThat(created.fileName()).isEqualTo("fileName " + i);
        assertThat(created.contentType()).isEqualTo("contentType " + i);
        assertThat(created.sizeBytes()).isEqualTo((long) (0 + (i % 104857601)));
        assertThat(created.checksum()).isEqualTo("checksum " + i);
        assertThat(created.publicLink()).isEqualTo(i % 2 == 0);
    }

    @Test
    void createAppliesDefaultsForOptionalFields() {
        AttachmentResponse created = service.create(AttachmentFixtures.requiredOnlyCreateRequest(1));
        assertThat(created.checksum()).isNull();
        assertThat(created.publicLink()).isEqualTo(false);
    }

    @Test
    void createRejectsInvalidRequest() {
        assertThatThrownBy(() -> service.create(new AttachmentCreateRequest(null, null, null, null, null)))
                .isInstanceOfSatisfying(ValidationException.class, e -> assertThat(e.errors())
                        .extracting(FieldError::field)
                        .contains("fileName", "contentType", "sizeBytes"));
    }

    @Test
    void getReturnsExistingResource() {
        AttachmentResponse created = service.create(validCreateRequest(1));
        assertThat(service.get(created.id())).isEqualTo(created);
    }

    @Test
    void getRejectsUnknownId() {
        assertThatThrownBy(() -> service.get(404L))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Attachment 404 not found");
    }

    @Test
    void updateChangesProvidedFields() {
        AttachmentResponse created = service.create(validCreateRequest(1));
        AttachmentResponse updated = service.update(created.id(), AttachmentFixtures.fullUpdateRequest());
        assertThat(updated.fileName()).isEqualTo("updated fileName");
        assertThat(updated.contentType()).isEqualTo("updated contentType");
        assertThat(updated.sizeBytes()).isEqualTo(0L);
        assertThat(updated.checksum()).isEqualTo("updated checksum");
        assertThat(updated.publicLink()).isEqualTo(true);
        assertThat(updated.status()).isEqualTo(created.status());
    }

    @Test
    void updateWithEmptyRequestKeepsValues() {
        AttachmentResponse created = service.create(validCreateRequest(1));
        AttachmentResponse kept = service.update(created.id(), AttachmentFixtures.emptyUpdateRequest());
        assertThat(kept.fileName()).isEqualTo(created.fileName());
        assertThat(kept.contentType()).isEqualTo(created.contentType());
        assertThat(kept.sizeBytes()).isEqualTo(created.sizeBytes());
        assertThat(kept.checksum()).isEqualTo(created.checksum());
        assertThat(kept.publicLink()).isEqualTo(created.publicLink());
    }

    @Test
    void updateRejectsUnknownId() {
        assertThatThrownBy(() -> service.update(404L, AttachmentFixtures.fullUpdateRequest()))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void updateRejectsTerminalResource() {
        AttachmentResponse created = service.create(validCreateRequest(1));
        service.changeStatus(created.id(), AttachmentStatus.FAILED);
        assertThatThrownBy(() -> service.update(created.id(), AttachmentFixtures.fullUpdateRequest()))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("can no longer be modified");
    }

    @Test
    void deleteRemovesResource() {
        AttachmentResponse created = service.create(validCreateRequest(1));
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
        String text = ("fileName " + i).toUpperCase();
        Page<AttachmentResponse> page = service.search(new AttachmentSearchCriteria(text, null), PageRequest.defaults());
        assertThat(page.content()).extracting(AttachmentResponse::id).containsExactly(2L);
        assertThat(service.search(new AttachmentSearchCriteria("no-match-anywhere", null), PageRequest.defaults()).content())
                .isEmpty();
    }

    @Test
    void searchFiltersByStatus() {
        createThree();
        service.changeStatus(1L, AttachmentStatus.AVAILABLE);
        Page<AttachmentResponse> page = service.search(AttachmentSearchCriteria.of(null, "AVAILABLE"), PageRequest.defaults());
        assertThat(page.content()).extracting(AttachmentResponse::id).containsExactly(1L);
        assertThat(service.search(AttachmentSearchCriteria.all(), PageRequest.defaults()).totalElements()).isEqualTo(3);
    }

    @Test
    void searchSortsByEveryField() {
        createThree();
        for (String field : AttachmentService.sortableFields()) {
            for (String direction : List.of("asc", "desc")) {
                assertThat(service.search(AttachmentSearchCriteria.all(), PageRequest.of(0, 10, field, direction)).content())
                        .hasSize(3);
            }
        }
        assertThat(service.search(AttachmentSearchCriteria.all(), PageRequest.of(0, 10, "id", "desc")).content())
                .extracting(AttachmentResponse::id).containsExactly(3L, 2L, 1L);
    }

    @Test
    void searchRejectsUnknownSortField() {
        assertThatThrownBy(() -> service.search(AttachmentSearchCriteria.all(), PageRequest.of(0, 10, "unknown", null)))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void searchPaginates() {
        for (int i = 1; i <= 5; i++) {
            service.create(validCreateRequest(i));
        }
        Page<AttachmentResponse> page = service.search(AttachmentSearchCriteria.all(), PageRequest.of(1, 2, "id", "asc"));
        assertThat(page.content()).extracting(AttachmentResponse::id).containsExactly(3L, 4L);
        assertThat(page.totalElements()).isEqualTo(5);
        assertThat(page.totalPages()).isEqualTo(3);
    }

    @Test
    void changeStatusFollowsAllowedTransitions() {
        AttachmentResponse created = service.create(validCreateRequest(1));
        AttachmentResponse changed = service.changeStatus(created.id(), AttachmentStatus.AVAILABLE);
        assertThat(changed.status()).isEqualTo("AVAILABLE");
    }

    @Test
    void changeStatusRejectsForbiddenTransition() {
        AttachmentResponse created = service.create(validCreateRequest(1));
        assertThatThrownBy(() -> service.changeStatus(created.id(), AttachmentStatus.UPLOADING))
                .isInstanceOf(ConflictException.class);
        assertThatThrownBy(() -> service.changeStatus(404L, AttachmentStatus.AVAILABLE))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void statisticsAggregatesResources() {
        createThree();
        service.changeStatus(1L, AttachmentStatus.AVAILABLE);
        AttachmentStatistics statistics = service.statistics();
        assertThat(statistics.total()).isEqualTo(3);
        assertThat(statistics.byStatus()).containsEntry("UPLOADING", 2L).containsEntry("AVAILABLE", 1L);
        assertThat(statistics.sizeBytesTotal()).isEqualTo(6L);
        assertThat(statistics.sizeBytesAverage()).isCloseTo(2.0, within(0.001));
        assertThat(statistics.publicLinkCount()).isEqualTo(1L);
    }

}
