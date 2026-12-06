package com.baeldung.sample.comment;



public record CommentCreateRequest(
        String author,
        String content,
        Integer likes,
        Boolean edited) {
}
