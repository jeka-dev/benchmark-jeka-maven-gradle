package com.baeldung.sample.comment;

import java.util.List;

import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

import com.baeldung.sample.common.PageRequest;

@Controller
public class CommentGraphQlController {

    private final CommentService service;

    public CommentGraphQlController(CommentService service) {
        this.service = service;
    }

    @QueryMapping("comment")
    public CommentResponse comment(@Argument("id") Long id) {
        return service.get(id);
    }

    @QueryMapping("comments")
    public List<CommentResponse> comments(@Argument("query") String query, @Argument("status") String status,
            @Argument("page") Integer page, @Argument("size") Integer size) {
        return service.search(CommentSearchCriteria.of(query, status), PageRequest.of(page, size, null, null)).content();
    }

    @MutationMapping("changeCommentStatus")
    public CommentResponse changeCommentStatus(@Argument("id") Long id, @Argument("status") String status) {
        return service.changeStatus(id, CommentStatus.parse(status));
    }

    @MutationMapping("deleteComment")
    public boolean deleteComment(@Argument("id") Long id) {
        service.delete(id);
        return true;
    }

}
