package com.baeldung.sample.team;



public record TeamUpdateRequest(
        String name,
        String description,
        Integer maxMembers,
        Boolean remote) {
}
