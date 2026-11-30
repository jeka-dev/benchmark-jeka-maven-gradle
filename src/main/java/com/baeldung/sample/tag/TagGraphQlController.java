package com.baeldung.sample.tag;

import java.util.List;

import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

import com.baeldung.sample.common.PageRequest;

@Controller
public class TagGraphQlController {

    private final TagService service;

    public TagGraphQlController(TagService service) {
        this.service = service;
    }

    @QueryMapping("tag")
    public TagResponse tag(@Argument("id") Long id) {
        return service.get(id);
    }

    @QueryMapping("tags")
    public List<TagResponse> tags(@Argument("query") String query, @Argument("status") String status,
            @Argument("page") Integer page, @Argument("size") Integer size) {
        return service.search(TagSearchCriteria.of(query, status), PageRequest.of(page, size, null, null)).content();
    }

    @MutationMapping("changeTagStatus")
    public TagResponse changeTagStatus(@Argument("id") Long id, @Argument("status") String status) {
        return service.changeStatus(id, TagStatus.parse(status));
    }

    @MutationMapping("deleteTag")
    public boolean deleteTag(@Argument("id") Long id) {
        service.delete(id);
        return true;
    }

}
