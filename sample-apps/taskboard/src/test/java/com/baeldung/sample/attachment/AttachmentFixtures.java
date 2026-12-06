package com.baeldung.sample.attachment;


import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

final class AttachmentFixtures {

    static final Instant NOW = Instant.parse("2026-01-15T10:00:00Z");

    static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    private AttachmentFixtures() {
    }

    static AttachmentService newService() {
        return new AttachmentService(new AttachmentRepository(), new AttachmentValidator(), new AttachmentMapper(), CLOCK);
    }

    static AttachmentCreateRequest validCreateRequest(int i) {
        return new AttachmentCreateRequest("fileName " + i, "contentType " + i, (long) (0 + (i % 104857601)), "checksum " + i, i % 2 == 0);
    }

    static AttachmentCreateRequest requiredOnlyCreateRequest(int i) {
        return new AttachmentCreateRequest("fileName " + i, "contentType " + i, (long) (0 + (i % 104857601)), null, null);
    }

    static AttachmentUpdateRequest fullUpdateRequest() {
        return new AttachmentUpdateRequest("updated fileName", "updated contentType", 0L, "updated checksum", true);
    }

    static AttachmentUpdateRequest emptyUpdateRequest() {
        return new AttachmentUpdateRequest(null, null, null, null, null);
    }

}
