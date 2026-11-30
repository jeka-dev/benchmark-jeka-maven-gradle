package com.baeldung.sample.notification;

import java.util.List;

import org.springframework.stereotype.Component;

@Component
public class NotificationMapper {

    public NotificationResponse toResponse(Notification entity) {
        return new NotificationResponse(
                entity.id(),
                entity.recipient(),
                entity.subject(),
                entity.body(),
                entity.retries(),
                entity.urgent(),
                entity.status().name(),
                entity.status().nextStatuses().stream().map(Enum::name).toList(),
                entity.createdAt(),
                entity.updatedAt());
    }

    public List<NotificationResponse> toResponses(List<Notification> entities) {
        return entities.stream().map(this::toResponse).toList();
    }

}
