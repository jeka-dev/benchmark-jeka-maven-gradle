package com.baeldung.sample.member;



public record MemberUpdateRequest(
        String firstName,
        String lastName,
        String email,
        String phone,
        Integer seniority,
        Boolean admin) {
}
