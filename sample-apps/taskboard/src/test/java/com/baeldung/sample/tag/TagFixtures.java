package com.baeldung.sample.tag;


import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

final class TagFixtures {

    static final Instant NOW = Instant.parse("2026-01-15T10:00:00Z");

    static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    private TagFixtures() {
    }

    static TagService newService() {
        return new TagService(new TagRepository(), new TagValidator(), new TagMapper(), CLOCK);
    }

    static TagCreateRequest validCreateRequest(int i) {
        return new TagCreateRequest("label " + i, "#%06d".formatted(i), (long) (0 + i));
    }

    static TagCreateRequest requiredOnlyCreateRequest(int i) {
        return new TagCreateRequest("label " + i, "#%06d".formatted(i), null);
    }

    static TagUpdateRequest fullUpdateRequest() {
        return new TagUpdateRequest("updated label", "#ffffff", 0L);
    }

    static TagUpdateRequest emptyUpdateRequest() {
        return new TagUpdateRequest(null, null, null);
    }

}
