package com.baeldung.sample.member;

import java.time.Instant;


import com.baeldung.sample.common.Identifiable;

public record Member(
        Long id,
        String firstName,
        String lastName,
        String email,
        String phone,
        int seniority,
        boolean admin,
        MemberStatus status,
        Instant createdAt,
        Instant updatedAt) implements Identifiable {

    public Member withId(Long newId) {
        return new Member(newId, firstName, lastName, email, phone, seniority, admin, status, createdAt, updatedAt);
    }

    public Member withStatus(MemberStatus newStatus, Instant at) {
        return new Member(id, firstName, lastName, email, phone, seniority, admin, newStatus, createdAt, at);
    }

}
