package com.baeldung.sample.project;

import java.util.List;

import org.springframework.stereotype.Component;

@Component
public class ProjectMapper {

    public ProjectResponse toResponse(Project entity) {
        return new ProjectResponse(
                entity.id(),
                entity.name(),
                entity.description(),
                entity.budget(),
                entity.startDate(),
                entity.endDate(),
                entity.confidential(),
                entity.status().name(),
                entity.status().nextStatuses().stream().map(Enum::name).toList(),
                entity.createdAt(),
                entity.updatedAt());
    }

    public List<ProjectResponse> toResponses(List<Project> entities) {
        return entities.stream().map(this::toResponse).toList();
    }

}
