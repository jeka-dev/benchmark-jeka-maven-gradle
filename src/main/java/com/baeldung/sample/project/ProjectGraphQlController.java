package com.baeldung.sample.project;

import java.util.List;

import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

import com.baeldung.sample.common.PageRequest;

@Controller
public class ProjectGraphQlController {

    private final ProjectService service;

    public ProjectGraphQlController(ProjectService service) {
        this.service = service;
    }

    @QueryMapping("project")
    public ProjectResponse project(@Argument("id") Long id) {
        return service.get(id);
    }

    @QueryMapping("projects")
    public List<ProjectResponse> projects(@Argument("query") String query, @Argument("status") String status,
            @Argument("page") Integer page, @Argument("size") Integer size) {
        return service.search(ProjectSearchCriteria.of(query, status), PageRequest.of(page, size, null, null)).content();
    }

    @MutationMapping("changeProjectStatus")
    public ProjectResponse changeProjectStatus(@Argument("id") Long id, @Argument("status") String status) {
        return service.changeStatus(id, ProjectStatus.parse(status));
    }

    @MutationMapping("deleteProject")
    public boolean deleteProject(@Argument("id") Long id) {
        service.delete(id);
        return true;
    }

}
