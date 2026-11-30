package com.baeldung.sample.attachment;

import java.util.List;

import org.springframework.stereotype.Repository;

import com.baeldung.sample.common.InMemoryRepository;

@Repository
public class AttachmentRepository extends InMemoryRepository<Attachment> {

    @Override
    protected Attachment withId(Attachment entity, Long id) {
        return entity.withId(id);
    }

    public List<Attachment> findByStatus(AttachmentStatus status) {
        return findAll(entity -> entity.status() == status);
    }

    public long countByStatus(AttachmentStatus status) {
        return findByStatus(status).size();
    }

}
