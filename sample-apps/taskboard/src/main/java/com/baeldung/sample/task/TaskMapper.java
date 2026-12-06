package com.baeldung.sample.task;

import java.util.List;

import org.springframework.stereotype.Component;

@Component
public class TaskMapper {

    public TaskResponse toResponse(Task entity) {
        return new TaskResponse(
                entity.id(),
                entity.title(),
                entity.description(),
                entity.priority(),
                entity.estimatedHours(),
                entity.dueDate(),
                entity.flagged(),
                entity.status().name(),
                entity.status().nextStatuses().stream().map(Enum::name).toList(),
                entity.createdAt(),
                entity.updatedAt());
    }

    public List<TaskResponse> toResponses(List<Task> entities) {
        return entities.stream().map(this::toResponse).toList();
    }

}
