package com.baeldung.sample.project;

import java.util.List;

import org.springframework.stereotype.Repository;

import com.baeldung.sample.common.InMemoryRepository;

@Repository
public class ProjectRepository extends InMemoryRepository<Project> {

    @Override
    protected Project withId(Project entity, Long id) {
        return entity.withId(id);
    }

    public List<Project> findByStatus(ProjectStatus status) {
        return findAll(entity -> entity.status() == status);
    }

    public long countByStatus(ProjectStatus status) {
        return findByStatus(status).size();
    }

    public boolean existsByNameIgnoreCase(String value) {
        return value != null && anyMatch(entity -> value.equalsIgnoreCase(entity.name()));
    }

}
