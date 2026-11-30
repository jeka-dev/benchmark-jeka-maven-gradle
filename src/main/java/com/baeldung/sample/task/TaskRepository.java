package com.baeldung.sample.task;

import java.util.List;

import org.springframework.stereotype.Repository;

import com.baeldung.sample.common.InMemoryRepository;

@Repository
public class TaskRepository extends InMemoryRepository<Task> {

    @Override
    protected Task withId(Task entity, Long id) {
        return entity.withId(id);
    }

    public List<Task> findByStatus(TaskStatus status) {
        return findAll(entity -> entity.status() == status);
    }

    public long countByStatus(TaskStatus status) {
        return findByStatus(status).size();
    }

}
