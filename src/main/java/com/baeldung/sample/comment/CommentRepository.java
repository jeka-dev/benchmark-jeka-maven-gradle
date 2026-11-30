package com.baeldung.sample.comment;

import java.util.List;

import org.springframework.stereotype.Repository;

import com.baeldung.sample.common.InMemoryRepository;

@Repository
public class CommentRepository extends InMemoryRepository<Comment> {

    @Override
    protected Comment withId(Comment entity, Long id) {
        return entity.withId(id);
    }

    public List<Comment> findByStatus(CommentStatus status) {
        return findAll(entity -> entity.status() == status);
    }

    public long countByStatus(CommentStatus status) {
        return findByStatus(status).size();
    }

}
