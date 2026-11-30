package com.baeldung.sample.member;



public record MemberCreateRequest(
        String firstName,
        String lastName,
        String email,
        String phone,
        Integer seniority,
        Boolean admin) {
}
