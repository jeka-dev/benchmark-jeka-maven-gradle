package com.baeldung.sample.common;

public class NotFoundException extends RuntimeException {

    private final String resource;

    private final Long id;

    public NotFoundException(String resource, Long id) {
        super("%s %s not found".formatted(resource, id));
        this.resource = resource;
        this.id = id;
    }

    public String resource() {
        return resource;
    }

    public Long id() {
        return id;
    }

}
