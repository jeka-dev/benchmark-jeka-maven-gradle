package com.baeldung.sample.project;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

final class ProjectFixtures {

    static final Instant NOW = Instant.parse("2026-01-15T10:00:00Z");

    static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    private ProjectFixtures() {
    }

    static ProjectService newService() {
        return new ProjectService(new ProjectRepository(), new ProjectValidator(), new ProjectMapper(), CLOCK);
    }

    static ProjectCreateRequest validCreateRequest(int i) {
        return new ProjectCreateRequest("name " + i, "description " + i, new BigDecimal(i * 10 + ".50"), LocalDate.of(2026, 3, 1).plusDays(i), LocalDate.of(2026, 3, 1).plusDays(i), i % 2 == 0);
    }

    static ProjectCreateRequest requiredOnlyCreateRequest(int i) {
        return new ProjectCreateRequest("name " + i, null, new BigDecimal(i * 10 + ".50"), LocalDate.of(2026, 3, 1).plusDays(i), null, null);
    }

    static ProjectUpdateRequest fullUpdateRequest() {
        return new ProjectUpdateRequest("updated name", "updated description", new BigDecimal("99.99"), LocalDate.of(2027, 1, 1), LocalDate.of(2027, 1, 1), true);
    }

    static ProjectUpdateRequest emptyUpdateRequest() {
        return new ProjectUpdateRequest(null, null, null, null, null, null);
    }

}
