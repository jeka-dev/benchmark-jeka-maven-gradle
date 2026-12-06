package com.baeldung.sample.comment;

import java.util.List;

import org.springframework.stereotype.Component;

@Component
public class CommentMapper {

    public CommentResponse toResponse(Comment entity) {
        return new CommentResponse(
                entity.id(),
                entity.author(),
                entity.content(),
                entity.likes(),
                entity.edited(),
                entity.status().name(),
                entity.status().nextStatuses().stream().map(Enum::name).toList(),
                entity.createdAt(),
                entity.updatedAt());
    }

    public List<CommentResponse> toResponses(List<Comment> entities) {
        return entities.stream().map(this::toResponse).toList();
    }

}
