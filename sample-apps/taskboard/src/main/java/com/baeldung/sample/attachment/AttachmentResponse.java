package com.baeldung.sample.attachment;

import java.time.Instant;
import java.util.List;


public record AttachmentResponse(
        Long id,
        String fileName,
        String contentType,
        long sizeBytes,
        String checksum,
        boolean publicLink,
        String status,
        List<String> nextStatuses,
        Instant createdAt,
        Instant updatedAt) {
}
