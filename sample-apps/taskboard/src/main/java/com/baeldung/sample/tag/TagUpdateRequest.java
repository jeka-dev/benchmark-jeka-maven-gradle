package com.baeldung.sample.tag;



public record TagUpdateRequest(
        String label,
        String color,
        Long usageCount) {
}
