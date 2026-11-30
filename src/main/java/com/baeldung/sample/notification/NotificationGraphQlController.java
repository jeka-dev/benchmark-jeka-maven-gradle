package com.baeldung.sample.notification;

import java.util.List;

import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

import com.baeldung.sample.common.PageRequest;

@Controller
public class NotificationGraphQlController {

    private final NotificationService service;

    public NotificationGraphQlController(NotificationService service) {
        this.service = service;
    }

    @QueryMapping("notification")
    public NotificationResponse notification(@Argument("id") Long id) {
        return service.get(id);
    }

    @QueryMapping("notifications")
    public List<NotificationResponse> notifications(@Argument("query") String query, @Argument("status") String status,
            @Argument("page") Integer page, @Argument("size") Integer size) {
        return service.search(NotificationSearchCriteria.of(query, status), PageRequest.of(page, size, null, null)).content();
    }

    @MutationMapping("changeNotificationStatus")
    public NotificationResponse changeNotificationStatus(@Argument("id") Long id, @Argument("status") String status) {
        return service.changeStatus(id, NotificationStatus.parse(status));
    }

    @MutationMapping("deleteNotification")
    public boolean deleteNotification(@Argument("id") Long id) {
        service.delete(id);
        return true;
    }

}
