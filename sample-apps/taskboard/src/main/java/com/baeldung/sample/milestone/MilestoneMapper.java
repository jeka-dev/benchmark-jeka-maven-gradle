package com.baeldung.sample.milestone;

import java.util.List;

import org.springframework.stereotype.Component;

@Component
public class MilestoneMapper {

    public MilestoneResponse toResponse(Milestone entity) {
        return new MilestoneResponse(
                entity.id(),
                entity.title(),
                entity.description(),
                entity.targetDate(),
                entity.progress(),
                entity.critical(),
                entity.status().name(),
                entity.status().nextStatuses().stream().map(Enum::name).toList(),
                entity.createdAt(),
                entity.updatedAt());
    }

    public List<MilestoneResponse> toResponses(List<Milestone> entities) {
        return entities.stream().map(this::toResponse).toList();
    }

}
