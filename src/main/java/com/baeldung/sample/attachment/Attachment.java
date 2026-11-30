package com.baeldung.sample.attachment;

import java.time.Instant;


import com.baeldung.sample.common.Identifiable;

public record Attachment(
        Long id,
        String fileName,
        String contentType,
        long sizeBytes,
        String checksum,
        boolean publicLink,
        AttachmentStatus status,
        Instant createdAt,
        Instant updatedAt) implements Identifiable {

    public Attachment withId(Long newId) {
        return new Attachment(newId, fileName, contentType, sizeBytes, checksum, publicLink, status, createdAt, updatedAt);
    }

    public Attachment withStatus(AttachmentStatus newStatus, Instant at) {
        return new Attachment(id, fileName, contentType, sizeBytes, checksum, publicLink, newStatus, createdAt, at);
    }

}
