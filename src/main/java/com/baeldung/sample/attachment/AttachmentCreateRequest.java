package com.baeldung.sample.attachment;



public record AttachmentCreateRequest(
        String fileName,
        String contentType,
        Long sizeBytes,
        String checksum,
        Boolean publicLink) {
}
