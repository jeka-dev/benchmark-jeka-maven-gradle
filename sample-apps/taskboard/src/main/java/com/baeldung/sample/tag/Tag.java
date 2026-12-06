package com.baeldung.sample.tag;

import java.time.Instant;


import com.baeldung.sample.common.Identifiable;

public record Tag(
        Long id,
        String label,
        String color,
        long usageCount,
        TagStatus status,
        Instant createdAt,
        Instant updatedAt) implements Identifiable {

    public Tag withId(Long newId) {
        return new Tag(newId, label, color, usageCount, status, createdAt, updatedAt);
    }

    public Tag withStatus(TagStatus newStatus, Instant at) {
        return new Tag(id, label, color, usageCount, newStatus, createdAt, at);
    }

}
