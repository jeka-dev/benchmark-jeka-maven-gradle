package com.baeldung.sample.team;

import java.util.List;

import org.springframework.stereotype.Repository;

import com.baeldung.sample.common.InMemoryRepository;

@Repository
public class TeamRepository extends InMemoryRepository<Team> {

    @Override
    protected Team withId(Team entity, Long id) {
        return entity.withId(id);
    }

    public List<Team> findByStatus(TeamStatus status) {
        return findAll(entity -> entity.status() == status);
    }

    public long countByStatus(TeamStatus status) {
        return findByStatus(status).size();
    }

    public boolean existsByNameIgnoreCase(String value) {
        return value != null && anyMatch(entity -> value.equalsIgnoreCase(entity.name()));
    }

}
