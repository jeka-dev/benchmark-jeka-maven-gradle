package com.baeldung.sample.team;



import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;

import com.baeldung.sample.common.FieldError;
import com.baeldung.sample.common.ValidationException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TeamValidatorTest {

    private final TeamValidator validator = new TeamValidator();

    @Test
    void acceptsValidRequests() {
        assertThatCode(() -> validator.validateCreate(TeamFixtures.validCreateRequest(1))).doesNotThrowAnyException();
        assertThatCode(() -> validator.validateCreate(TeamFixtures.requiredOnlyCreateRequest(1))).doesNotThrowAnyException();
        assertThatCode(() -> validator.validateUpdate(TeamFixtures.fullUpdateRequest())).doesNotThrowAnyException();
        assertThatCode(() -> validator.validateUpdate(TeamFixtures.emptyUpdateRequest())).doesNotThrowAnyException();
    }

    @Test
    void createRejectsNameNull() {
        int i = 1;
        var request = new TeamCreateRequest(null, "description " + i, 1 + (i % 50), i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "name");
    }

    @Test
    void createRejectsNameBlank() {
        int i = 1;
        var request = new TeamCreateRequest("   ", "description " + i, 1 + (i % 50), i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "name");
    }

    @Test
    void createRejectsNameTooLong() {
        int i = 1;
        var request = new TeamCreateRequest("x".repeat(61), "description " + i, 1 + (i % 50), i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "name");
    }

    @Test
    void createRejectsDescriptionTooLong() {
        int i = 1;
        var request = new TeamCreateRequest("name " + i, "x".repeat(501), 1 + (i % 50), i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "description");
    }

    @Test
    void createRejectsMaxMembersNull() {
        int i = 1;
        var request = new TeamCreateRequest("name " + i, "description " + i, null, i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "maxMembers");
    }

    @Test
    void createRejectsMaxMembersBelowMinimum() {
        int i = 1;
        var request = new TeamCreateRequest("name " + i, "description " + i, 0, i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "maxMembers");
    }

    @Test
    void createRejectsMaxMembersAboveMaximum() {
        int i = 1;
        var request = new TeamCreateRequest("name " + i, "description " + i, 51, i % 2 == 0);
        assertInvalid(() -> validator.validateCreate(request), "maxMembers");
    }

    @Test
    void updateRejectsNameBlank() {
        var request = new TeamUpdateRequest("   ", "updated description", 1, true);
        assertInvalid(() -> validator.validateUpdate(request), "name");
    }

    @Test
    void updateRejectsNameTooLong() {
        var request = new TeamUpdateRequest("x".repeat(61), "updated description", 1, true);
        assertInvalid(() -> validator.validateUpdate(request), "name");
    }

    @Test
    void updateRejectsDescriptionTooLong() {
        var request = new TeamUpdateRequest("updated name", "x".repeat(501), 1, true);
        assertInvalid(() -> validator.validateUpdate(request), "description");
    }

    @Test
    void updateRejectsMaxMembersBelowMinimum() {
        var request = new TeamUpdateRequest("updated name", "updated description", 0, true);
        assertInvalid(() -> validator.validateUpdate(request), "maxMembers");
    }

    @Test
    void updateRejectsMaxMembersAboveMaximum() {
        var request = new TeamUpdateRequest("updated name", "updated description", 51, true);
        assertInvalid(() -> validator.validateUpdate(request), "maxMembers");
    }

    private static void assertInvalid(ThrowingCallable call, String field) {
        assertThatThrownBy(call).isInstanceOfSatisfying(ValidationException.class,
                e -> assertThat(e.errors()).extracting(FieldError::field).contains(field));
    }

}
