package com.baeldung.sample.comment;



public record CommentUpdateRequest(
        String author,
        String content,
        Integer likes,
        Boolean edited) {
}
