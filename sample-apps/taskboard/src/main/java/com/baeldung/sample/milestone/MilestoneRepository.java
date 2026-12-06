package com.baeldung.sample.milestone;

import java.util.List;

import org.springframework.stereotype.Repository;

import com.baeldung.sample.common.InMemoryRepository;

@Repository
public class MilestoneRepository extends InMemoryRepository<Milestone> {

    @Override
    protected Milestone withId(Milestone entity, Long id) {
        return entity.withId(id);
    }

    public List<Milestone> findByStatus(MilestoneStatus status) {
        return findAll(entity -> entity.status() == status);
    }

    public long countByStatus(MilestoneStatus status) {
        return findByStatus(status).size();
    }

}
