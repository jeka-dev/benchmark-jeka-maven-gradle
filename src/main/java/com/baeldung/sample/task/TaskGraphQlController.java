package com.baeldung.sample.task;

import java.util.List;

import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

import com.baeldung.sample.common.PageRequest;

@Controller
public class TaskGraphQlController {

    private final TaskService service;

    public TaskGraphQlController(TaskService service) {
        this.service = service;
    }

    @QueryMapping("task")
    public TaskResponse task(@Argument("id") Long id) {
        return service.get(id);
    }

    @QueryMapping("tasks")
    public List<TaskResponse> tasks(@Argument("query") String query, @Argument("status") String status,
            @Argument("page") Integer page, @Argument("size") Integer size) {
        return service.search(TaskSearchCriteria.of(query, status), PageRequest.of(page, size, null, null)).content();
    }

    @MutationMapping("changeTaskStatus")
    public TaskResponse changeTaskStatus(@Argument("id") Long id, @Argument("status") String status) {
        return service.changeStatus(id, TaskStatus.parse(status));
    }

    @MutationMapping("deleteTask")
    public boolean deleteTask(@Argument("id") Long id) {
        service.delete(id);
        return true;
    }

}
