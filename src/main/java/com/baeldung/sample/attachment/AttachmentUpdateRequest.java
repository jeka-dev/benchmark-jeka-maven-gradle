package com.baeldung.sample.attachment;



public record AttachmentUpdateRequest(
        String fileName,
        String contentType,
        Long sizeBytes,
        String checksum,
        Boolean publicLink) {
}
