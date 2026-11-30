package com.baeldung.sample.comment;

import java.time.Instant;
import java.util.List;


public record CommentResponse(
        Long id,
        String author,
        String content,
        int likes,
        boolean edited,
        String status,
        List<String> nextStatuses,
        Instant createdAt,
        Instant updatedAt) {
}
