package com.baeldung.sample.tag;

import java.util.List;

import org.springframework.stereotype.Repository;

import com.baeldung.sample.common.InMemoryRepository;

@Repository
public class TagRepository extends InMemoryRepository<Tag> {

    @Override
    protected Tag withId(Tag entity, Long id) {
        return entity.withId(id);
    }

    public List<Tag> findByStatus(TagStatus status) {
        return findAll(entity -> entity.status() == status);
    }

    public long countByStatus(TagStatus status) {
        return findByStatus(status).size();
    }

    public boolean existsByLabelIgnoreCase(String value) {
        return value != null && anyMatch(entity -> value.equalsIgnoreCase(entity.label()));
    }

}
