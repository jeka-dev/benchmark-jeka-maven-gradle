package com.baeldung.sample.member;


import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

final class MemberFixtures {

    static final Instant NOW = Instant.parse("2026-01-15T10:00:00Z");

    static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    private MemberFixtures() {
    }

    static MemberService newService() {
        return new MemberService(new MemberRepository(), new MemberValidator(), new MemberMapper(), CLOCK);
    }

    static MemberCreateRequest validCreateRequest(int i) {
        return new MemberCreateRequest("firstName " + i, "lastName " + i, "user" + i + "@example.com", "phone " + i, 0 + (i % 41), i % 2 == 0);
    }

    static MemberCreateRequest requiredOnlyCreateRequest(int i) {
        return new MemberCreateRequest("firstName " + i, "lastName " + i, "user" + i + "@example.com", null, null, null);
    }

    static MemberUpdateRequest fullUpdateRequest() {
        return new MemberUpdateRequest("updated firstName", "updated lastName", "updated@example.com", "updated phone", 0, true);
    }

    static MemberUpdateRequest emptyUpdateRequest() {
        return new MemberUpdateRequest(null, null, null, null, null, null);
    }

}
