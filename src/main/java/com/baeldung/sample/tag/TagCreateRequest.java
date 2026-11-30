package com.baeldung.sample.tag;



public record TagCreateRequest(
        String label,
        String color,
        Long usageCount) {
}
