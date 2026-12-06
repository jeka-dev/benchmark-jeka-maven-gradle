package com.baeldung.sample.team;



public record TeamCreateRequest(
        String name,
        String description,
        Integer maxMembers,
        Boolean remote) {
}
