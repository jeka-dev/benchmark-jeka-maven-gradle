package com.baeldung.sample.team;

import java.util.List;

import org.springframework.stereotype.Component;

@Component
public class TeamMapper {

    public TeamResponse toResponse(Team entity) {
        return new TeamResponse(
                entity.id(),
                entity.name(),
                entity.description(),
                entity.maxMembers(),
                entity.remote(),
                entity.status().name(),
                entity.status().nextStatuses().stream().map(Enum::name).toList(),
                entity.createdAt(),
                entity.updatedAt());
    }

    public List<TeamResponse> toResponses(List<Team> entities) {
        return entities.stream().map(this::toResponse).toList();
    }

}
