package com.baeldung.sample.comment;

import java.time.Instant;


import com.baeldung.sample.common.Identifiable;

public record Comment(
        Long id,
        String author,
        String content,
        int likes,
        boolean edited,
        CommentStatus status,
        Instant createdAt,
        Instant updatedAt) implements Identifiable {

    public Comment withId(Long newId) {
        return new Comment(newId, author, content, likes, edited, status, createdAt, updatedAt);
    }

    public Comment withStatus(CommentStatus newStatus, Instant at) {
        return new Comment(id, author, content, likes, edited, newStatus, createdAt, at);
    }

}
