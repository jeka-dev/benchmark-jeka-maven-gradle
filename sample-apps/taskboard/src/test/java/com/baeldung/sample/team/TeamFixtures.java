package com.baeldung.sample.team;


import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

final class TeamFixtures {

    static final Instant NOW = Instant.parse("2026-01-15T10:00:00Z");

    static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    private TeamFixtures() {
    }

    static TeamService newService() {
        return new TeamService(new TeamRepository(), new TeamValidator(), new TeamMapper(), CLOCK);
    }

    static TeamCreateRequest validCreateRequest(int i) {
        return new TeamCreateRequest("name " + i, "description " + i, 1 + (i % 50), i % 2 == 0);
    }

    static TeamCreateRequest requiredOnlyCreateRequest(int i) {
        return new TeamCreateRequest("name " + i, null, 1 + (i % 50), null);
    }

    static TeamUpdateRequest fullUpdateRequest() {
        return new TeamUpdateRequest("updated name", "updated description", 1, true);
    }

    static TeamUpdateRequest emptyUpdateRequest() {
        return new TeamUpdateRequest(null, null, null, null);
    }

}
