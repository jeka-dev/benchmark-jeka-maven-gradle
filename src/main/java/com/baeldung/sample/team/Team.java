package com.baeldung.sample.team;

import java.time.Instant;


import com.baeldung.sample.common.Identifiable;

public record Team(
        Long id,
        String name,
        String description,
        int maxMembers,
        boolean remote,
        TeamStatus status,
        Instant createdAt,
        Instant updatedAt) implements Identifiable {

    public Team withId(Long newId) {
        return new Team(newId, name, description, maxMembers, remote, status, createdAt, updatedAt);
    }

    public Team withStatus(TeamStatus newStatus, Instant at) {
        return new Team(id, name, description, maxMembers, remote, newStatus, createdAt, at);
    }

}
