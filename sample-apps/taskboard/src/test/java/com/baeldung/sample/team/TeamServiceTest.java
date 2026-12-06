package com.baeldung.sample.team;


import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.baeldung.sample.common.ConflictException;
import com.baeldung.sample.common.FieldError;
import com.baeldung.sample.common.NotFoundException;
import com.baeldung.sample.common.Page;
import com.baeldung.sample.common.PageRequest;
import com.baeldung.sample.common.ValidationException;

import static com.baeldung.sample.team.TeamFixtures.NOW;
import static com.baeldung.sample.team.TeamFixtures.validCreateRequest;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

class TeamServiceTest {

    private TeamService service;

    @BeforeEach
    void setUp() {
        service = TeamFixtures.newService();
    }

    private void createThree() {
        for (int i = 1; i <= 3; i++) {
            service.create(validCreateRequest(i));
        }
    }

    @Test
    void createAssignsIdStatusAndTimestamps() {
        int i = 1;
        TeamResponse created = service.create(validCreateRequest(i));
        assertThat(created.id()).isEqualTo(1L);
        assertThat(created.status()).isEqualTo("FORMING");
        assertThat(created.nextStatuses()).containsExactly("ACTIVE", "DISBANDED");
        assertThat(created.createdAt()).isEqualTo(NOW);
        assertThat(created.updatedAt()).isEqualTo(NOW);
        assertThat(created.name()).isEqualTo("name " + i);
        assertThat(created.description()).isEqualTo("description " + i);
        assertThat(created.maxMembers()).isEqualTo(1 + (i % 50));
        assertThat(created.remote()).isEqualTo(i % 2 == 0);
    }

    @Test
    void createAppliesDefaultsForOptionalFields() {
        TeamResponse created = service.create(TeamFixtures.requiredOnlyCreateRequest(1));
        assertThat(created.description()).isNull();
        assertThat(created.remote()).isEqualTo(false);
    }

    @Test
    void createRejectsInvalidRequest() {
        assertThatThrownBy(() -> service.create(new TeamCreateRequest(null, null, null, null)))
                .isInstanceOfSatisfying(ValidationException.class, e -> assertThat(e.errors())
                        .extracting(FieldError::field)
                        .contains("name", "maxMembers"));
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
        TeamResponse second = service.create(validCreateRequest(2));
        int i = 1;
        TeamUpdateRequest request = new TeamUpdateRequest("name " + i, "updated description", 1, true);
        assertThatThrownBy(() -> service.update(second.id(), request)).isInstanceOf(ConflictException.class);
    }

    @Test
    void updateAcceptsOwnNameWithDifferentCase() {
        TeamResponse created = service.create(validCreateRequest(1));
        TeamUpdateRequest request = new TeamUpdateRequest(created.name().toUpperCase(), null, null, null);
        assertThat(service.update(created.id(), request).name()).isEqualTo(created.name().toUpperCase());
    }

    @Test
    void getReturnsExistingResource() {
        TeamResponse created = service.create(validCreateRequest(1));
        assertThat(service.get(created.id())).isEqualTo(created);
    }

    @Test
    void getRejectsUnknownId() {
        assertThatThrownBy(() -> service.get(404L))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Team 404 not found");
    }

    @Test
    void updateChangesProvidedFields() {
        TeamResponse created = service.create(validCreateRequest(1));
        TeamResponse updated = service.update(created.id(), TeamFixtures.fullUpdateRequest());
        assertThat(updated.name()).isEqualTo("updated name");
        assertThat(updated.description()).isEqualTo("updated description");
        assertThat(updated.maxMembers()).isEqualTo(1);
        assertThat(updated.remote()).isEqualTo(true);
        assertThat(updated.status()).isEqualTo(created.status());
    }

    @Test
    void updateWithEmptyRequestKeepsValues() {
        TeamResponse created = service.create(validCreateRequest(1));
        TeamResponse kept = service.update(created.id(), TeamFixtures.emptyUpdateRequest());
        assertThat(kept.name()).isEqualTo(created.name());
        assertThat(kept.description()).isEqualTo(created.description());
        assertThat(kept.maxMembers()).isEqualTo(created.maxMembers());
        assertThat(kept.remote()).isEqualTo(created.remote());
    }

    @Test
    void updateRejectsUnknownId() {
        assertThatThrownBy(() -> service.update(404L, TeamFixtures.fullUpdateRequest()))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void updateRejectsTerminalResource() {
        TeamResponse created = service.create(validCreateRequest(1));
        service.changeStatus(created.id(), TeamStatus.DISBANDED);
        assertThatThrownBy(() -> service.update(created.id(), TeamFixtures.fullUpdateRequest()))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("can no longer be modified");
    }

    @Test
    void deleteRemovesResource() {
        TeamResponse created = service.create(validCreateRequest(1));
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
        Page<TeamResponse> page = service.search(new TeamSearchCriteria(text, null), PageRequest.defaults());
        assertThat(page.content()).extracting(TeamResponse::id).containsExactly(2L);
        assertThat(service.search(new TeamSearchCriteria("no-match-anywhere", null), PageRequest.defaults()).content())
                .isEmpty();
    }

    @Test
    void searchFiltersByStatus() {
        createThree();
        service.changeStatus(1L, TeamStatus.ACTIVE);
        Page<TeamResponse> page = service.search(TeamSearchCriteria.of(null, "ACTIVE"), PageRequest.defaults());
        assertThat(page.content()).extracting(TeamResponse::id).containsExactly(1L);
        assertThat(service.search(TeamSearchCriteria.all(), PageRequest.defaults()).totalElements()).isEqualTo(3);
    }

    @Test
    void searchSortsByEveryField() {
        createThree();
        for (String field : TeamService.sortableFields()) {
            for (String direction : List.of("asc", "desc")) {
                assertThat(service.search(TeamSearchCriteria.all(), PageRequest.of(0, 10, field, direction)).content())
                        .hasSize(3);
            }
        }
        assertThat(service.search(TeamSearchCriteria.all(), PageRequest.of(0, 10, "id", "desc")).content())
                .extracting(TeamResponse::id).containsExactly(3L, 2L, 1L);
    }

    @Test
    void searchRejectsUnknownSortField() {
        assertThatThrownBy(() -> service.search(TeamSearchCriteria.all(), PageRequest.of(0, 10, "unknown", null)))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void searchPaginates() {
        for (int i = 1; i <= 5; i++) {
            service.create(validCreateRequest(i));
        }
        Page<TeamResponse> page = service.search(TeamSearchCriteria.all(), PageRequest.of(1, 2, "id", "asc"));
        assertThat(page.content()).extracting(TeamResponse::id).containsExactly(3L, 4L);
        assertThat(page.totalElements()).isEqualTo(5);
        assertThat(page.totalPages()).isEqualTo(3);
    }

    @Test
    void changeStatusFollowsAllowedTransitions() {
        TeamResponse created = service.create(validCreateRequest(1));
        TeamResponse changed = service.changeStatus(created.id(), TeamStatus.ACTIVE);
        assertThat(changed.status()).isEqualTo("ACTIVE");
    }

    @Test
    void changeStatusRejectsForbiddenTransition() {
        TeamResponse created = service.create(validCreateRequest(1));
        assertThatThrownBy(() -> service.changeStatus(created.id(), TeamStatus.FORMING))
                .isInstanceOf(ConflictException.class);
        assertThatThrownBy(() -> service.changeStatus(404L, TeamStatus.ACTIVE))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void statisticsAggregatesResources() {
        createThree();
        service.changeStatus(1L, TeamStatus.ACTIVE);
        TeamStatistics statistics = service.statistics();
        assertThat(statistics.total()).isEqualTo(3);
        assertThat(statistics.byStatus()).containsEntry("FORMING", 2L).containsEntry("ACTIVE", 1L);
        assertThat(statistics.maxMembersTotal()).isEqualTo(9L);
        assertThat(statistics.maxMembersAverage()).isCloseTo(3.0, within(0.001));
        assertThat(statistics.remoteCount()).isEqualTo(1L);
    }

}
