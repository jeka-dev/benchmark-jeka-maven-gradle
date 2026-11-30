package com.baeldung.sample.tag;

import java.util.List;

import org.springframework.stereotype.Component;

@Component
public class TagMapper {

    public TagResponse toResponse(Tag entity) {
        return new TagResponse(
                entity.id(),
                entity.label(),
                entity.color(),
                entity.usageCount(),
                entity.status().name(),
                entity.status().nextStatuses().stream().map(Enum::name).toList(),
                entity.createdAt(),
                entity.updatedAt());
    }

    public List<TagResponse> toResponses(List<Tag> entities) {
        return entities.stream().map(this::toResponse).toList();
    }

}
