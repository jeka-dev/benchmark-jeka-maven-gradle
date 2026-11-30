package com.baeldung.sample.member;

import java.time.Instant;
import java.util.List;


public record MemberResponse(
        Long id,
        String firstName,
        String lastName,
        String email,
        String phone,
        int seniority,
        boolean admin,
        String status,
        List<String> nextStatuses,
        Instant createdAt,
        Instant updatedAt) {
}
