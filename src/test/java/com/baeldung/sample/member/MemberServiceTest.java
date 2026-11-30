package com.baeldung.sample.member;


import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.baeldung.sample.common.ConflictException;
import com.baeldung.sample.common.FieldError;
import com.baeldung.sample.common.NotFoundException;
import com.baeldung.sample.common.Page;
import com.baeldung.sample.common.PageRequest;
import com.baeldung.sample.common.ValidationException;

import static com.baeldung.sample.member.MemberFixtures.NOW;
import static com.baeldung.sample.member.MemberFixtures.validCreateRequest;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

class MemberServiceTest {

    private MemberService service;

    @BeforeEach
    void setUp() {
        service = MemberFixtures.newService();
    }

    private void createThree() {
        for (int i = 1; i <= 3; i++) {
            service.create(validCreateRequest(i));
        }
    }

    @Test
    void createAssignsIdStatusAndTimestamps() {
        int i = 1;
        MemberResponse created = service.create(validCreateRequest(i));
        assertThat(created.id()).isEqualTo(1L);
        assertThat(created.status()).isEqualTo("INVITED");
        assertThat(created.nextStatuses()).containsExactly("ACTIVE", "REVOKED");
        assertThat(created.createdAt()).isEqualTo(NOW);
        assertThat(created.updatedAt()).isEqualTo(NOW);
        assertThat(created.firstName()).isEqualTo("firstName " + i);
        assertThat(created.lastName()).isEqualTo("lastName " + i);
        assertThat(created.email()).isEqualTo("user" + i + "@example.com");
        assertThat(created.phone()).isEqualTo("phone " + i);
        assertThat(created.seniority()).isEqualTo(0 + (i % 41));
        assertThat(created.admin()).isEqualTo(i % 2 == 0);
    }

    @Test
    void createAppliesDefaultsForOptionalFields() {
        MemberResponse created = service.create(MemberFixtures.requiredOnlyCreateRequest(1));
        assertThat(created.phone()).isNull();
        assertThat(created.seniority()).isEqualTo(0);
        assertThat(created.admin()).isEqualTo(false);
    }

    @Test
    void createRejectsInvalidRequest() {
        assertThatThrownBy(() -> service.create(new MemberCreateRequest(null, null, null, null, null, null)))
                .isInstanceOfSatisfying(ValidationException.class, e -> assertThat(e.errors())
                        .extracting(FieldError::field)
                        .contains("firstName", "lastName", "email"));
    }

    @Test
    void createRejectsDuplicateEmail() {
        service.create(validCreateRequest(1));
        assertThatThrownBy(() -> service.create(validCreateRequest(1)))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("already exists");
    }

    @Test
    void updateRejectsDuplicateEmail() {
        service.create(validCreateRequest(1));
        MemberResponse second = service.create(validCreateRequest(2));
        int i = 1;
        MemberUpdateRequest request = new MemberUpdateRequest("updated firstName", "updated lastName", "user" + i + "@example.com", "updated phone", 0, true);
        assertThatThrownBy(() -> service.update(second.id(), request)).isInstanceOf(ConflictException.class);
    }

    @Test
    void updateAcceptsOwnEmailWithDifferentCase() {
        MemberResponse created = service.create(validCreateRequest(1));
        MemberUpdateRequest request = new MemberUpdateRequest(null, null, created.email().toUpperCase(), null, null, null);
        assertThat(service.update(created.id(), request).email()).isEqualTo(created.email().toUpperCase());
    }

    @Test
    void getReturnsExistingResource() {
        MemberResponse created = service.create(validCreateRequest(1));
        assertThat(service.get(created.id())).isEqualTo(created);
    }

    @Test
    void getRejectsUnknownId() {
        assertThatThrownBy(() -> service.get(404L))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Member 404 not found");
    }

    @Test
    void updateChangesProvidedFields() {
        MemberResponse created = service.create(validCreateRequest(1));
        MemberResponse updated = service.update(created.id(), MemberFixtures.fullUpdateRequest());
        assertThat(updated.firstName()).isEqualTo("updated firstName");
        assertThat(updated.lastName()).isEqualTo("updated lastName");
        assertThat(updated.email()).isEqualTo("updated@example.com");
        assertThat(updated.phone()).isEqualTo("updated phone");
        assertThat(updated.seniority()).isEqualTo(0);
        assertThat(updated.admin()).isEqualTo(true);
        assertThat(updated.status()).isEqualTo(created.status());
    }

    @Test
    void updateWithEmptyRequestKeepsValues() {
        MemberResponse created = service.create(validCreateRequest(1));
        MemberResponse kept = service.update(created.id(), MemberFixtures.emptyUpdateRequest());
        assertThat(kept.firstName()).isEqualTo(created.firstName());
        assertThat(kept.lastName()).isEqualTo(created.lastName());
        assertThat(kept.email()).isEqualTo(created.email());
        assertThat(kept.phone()).isEqualTo(created.phone());
        assertThat(kept.seniority()).isEqualTo(created.seniority());
        assertThat(kept.admin()).isEqualTo(created.admin());
    }

    @Test
    void updateRejectsUnknownId() {
        assertThatThrownBy(() -> service.update(404L, MemberFixtures.fullUpdateRequest()))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void updateRejectsTerminalResource() {
        MemberResponse created = service.create(validCreateRequest(1));
        service.changeStatus(created.id(), MemberStatus.REVOKED);
        assertThatThrownBy(() -> service.update(created.id(), MemberFixtures.fullUpdateRequest()))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("can no longer be modified");
    }

    @Test
    void deleteRemovesResource() {
        MemberResponse created = service.create(validCreateRequest(1));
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
        String text = ("firstName " + i).toUpperCase();
        Page<MemberResponse> page = service.search(new MemberSearchCriteria(text, null), PageRequest.defaults());
        assertThat(page.content()).extracting(MemberResponse::id).containsExactly(2L);
        assertThat(service.search(new MemberSearchCriteria("no-match-anywhere", null), PageRequest.defaults()).content())
                .isEmpty();
    }

    @Test
    void searchFiltersByStatus() {
        createThree();
        service.changeStatus(1L, MemberStatus.ACTIVE);
        Page<MemberResponse> page = service.search(MemberSearchCriteria.of(null, "ACTIVE"), PageRequest.defaults());
        assertThat(page.content()).extracting(MemberResponse::id).containsExactly(1L);
        assertThat(service.search(MemberSearchCriteria.all(), PageRequest.defaults()).totalElements()).isEqualTo(3);
    }

    @Test
    void searchSortsByEveryField() {
        createThree();
        for (String field : MemberService.sortableFields()) {
            for (String direction : List.of("asc", "desc")) {
                assertThat(service.search(MemberSearchCriteria.all(), PageRequest.of(0, 10, field, direction)).content())
                        .hasSize(3);
            }
        }
        assertThat(service.search(MemberSearchCriteria.all(), PageRequest.of(0, 10, "id", "desc")).content())
                .extracting(MemberResponse::id).containsExactly(3L, 2L, 1L);
    }

    @Test
    void searchRejectsUnknownSortField() {
        assertThatThrownBy(() -> service.search(MemberSearchCriteria.all(), PageRequest.of(0, 10, "unknown", null)))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void searchPaginates() {
        for (int i = 1; i <= 5; i++) {
            service.create(validCreateRequest(i));
        }
        Page<MemberResponse> page = service.search(MemberSearchCriteria.all(), PageRequest.of(1, 2, "id", "asc"));
        assertThat(page.content()).extracting(MemberResponse::id).containsExactly(3L, 4L);
        assertThat(page.totalElements()).isEqualTo(5);
        assertThat(page.totalPages()).isEqualTo(3);
    }

    @Test
    void changeStatusFollowsAllowedTransitions() {
        MemberResponse created = service.create(validCreateRequest(1));
        MemberResponse changed = service.changeStatus(created.id(), MemberStatus.ACTIVE);
        assertThat(changed.status()).isEqualTo("ACTIVE");
    }

    @Test
    void changeStatusRejectsForbiddenTransition() {
        MemberResponse created = service.create(validCreateRequest(1));
        assertThatThrownBy(() -> service.changeStatus(created.id(), MemberStatus.INVITED))
                .isInstanceOf(ConflictException.class);
        assertThatThrownBy(() -> service.changeStatus(404L, MemberStatus.ACTIVE))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void statisticsAggregatesResources() {
        createThree();
        service.changeStatus(1L, MemberStatus.ACTIVE);
        MemberStatistics statistics = service.statistics();
        assertThat(statistics.total()).isEqualTo(3);
        assertThat(statistics.byStatus()).containsEntry("INVITED", 2L).containsEntry("ACTIVE", 1L);
        assertThat(statistics.seniorityTotal()).isEqualTo(6L);
        assertThat(statistics.seniorityAverage()).isCloseTo(2.0, within(0.001));
        assertThat(statistics.adminCount()).isEqualTo(1L);
    }

}
