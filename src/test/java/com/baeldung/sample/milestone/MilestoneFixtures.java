package com.baeldung.sample.milestone;

import java.time.LocalDate;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

final class MilestoneFixtures {

    static final Instant NOW = Instant.parse("2026-01-15T10:00:00Z");

    static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    private MilestoneFixtures() {
    }

    static MilestoneService newService() {
        return new MilestoneService(new MilestoneRepository(), new MilestoneValidator(), new MilestoneMapper(), CLOCK);
    }

    static MilestoneCreateRequest validCreateRequest(int i) {
        return new MilestoneCreateRequest("title " + i, "description " + i, LocalDate.of(2026, 3, 1).plusDays(i), 0 + (i % 101), i % 2 == 0);
    }

    static MilestoneCreateRequest requiredOnlyCreateRequest(int i) {
        return new MilestoneCreateRequest("title " + i, null, LocalDate.of(2026, 3, 1).plusDays(i), null, null);
    }

    static MilestoneUpdateRequest fullUpdateRequest() {
        return new MilestoneUpdateRequest("updated title", "updated description", LocalDate.of(2027, 1, 1), 0, true);
    }

    static MilestoneUpdateRequest emptyUpdateRequest() {
        return new MilestoneUpdateRequest(null, null, null, null, null);
    }

}
