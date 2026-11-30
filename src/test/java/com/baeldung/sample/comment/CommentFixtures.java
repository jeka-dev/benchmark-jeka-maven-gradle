package com.baeldung.sample.comment;


import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

final class CommentFixtures {

    static final Instant NOW = Instant.parse("2026-01-15T10:00:00Z");

    static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    private CommentFixtures() {
    }

    static CommentService newService() {
        return new CommentService(new CommentRepository(), new CommentValidator(), new CommentMapper(), CLOCK);
    }

    static CommentCreateRequest validCreateRequest(int i) {
        return new CommentCreateRequest("author " + i, "content " + i, 0 + i, i % 2 == 0);
    }

    static CommentCreateRequest requiredOnlyCreateRequest(int i) {
        return new CommentCreateRequest("author " + i, "content " + i, null, null);
    }

    static CommentUpdateRequest fullUpdateRequest() {
        return new CommentUpdateRequest("updated author", "updated content", 0, true);
    }

    static CommentUpdateRequest emptyUpdateRequest() {
        return new CommentUpdateRequest(null, null, null, null);
    }

}
