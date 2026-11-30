package com.baeldung.sample.notification;

import java.util.List;

import org.springframework.stereotype.Repository;

import com.baeldung.sample.common.InMemoryRepository;

@Repository
public class NotificationRepository extends InMemoryRepository<Notification> {

    @Override
    protected Notification withId(Notification entity, Long id) {
        return entity.withId(id);
    }

    public List<Notification> findByStatus(NotificationStatus status) {
        return findAll(entity -> entity.status() == status);
    }

    public long countByStatus(NotificationStatus status) {
        return findByStatus(status).size();
    }

}
