package com.baeldung.sample.attachment;

import java.util.List;

import org.springframework.stereotype.Component;

@Component
public class AttachmentMapper {

    public AttachmentResponse toResponse(Attachment entity) {
        return new AttachmentResponse(
                entity.id(),
                entity.fileName(),
                entity.contentType(),
                entity.sizeBytes(),
                entity.checksum(),
                entity.publicLink(),
                entity.status().name(),
                entity.status().nextStatuses().stream().map(Enum::name).toList(),
                entity.createdAt(),
                entity.updatedAt());
    }

    public List<AttachmentResponse> toResponses(List<Attachment> entities) {
        return entities.stream().map(this::toResponse).toList();
    }

}
