package com.baeldung.sample.attachment;

import java.util.List;

import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

import com.baeldung.sample.common.PageRequest;

@Controller
public class AttachmentGraphQlController {

    private final AttachmentService service;

    public AttachmentGraphQlController(AttachmentService service) {
        this.service = service;
    }

    @QueryMapping("attachment")
    public AttachmentResponse attachment(@Argument("id") Long id) {
        return service.get(id);
    }

    @QueryMapping("attachments")
    public List<AttachmentResponse> attachments(@Argument("query") String query, @Argument("status") String status,
            @Argument("page") Integer page, @Argument("size") Integer size) {
        return service.search(AttachmentSearchCriteria.of(query, status), PageRequest.of(page, size, null, null)).content();
    }

    @MutationMapping("changeAttachmentStatus")
    public AttachmentResponse changeAttachmentStatus(@Argument("id") Long id, @Argument("status") String status) {
        return service.changeStatus(id, AttachmentStatus.parse(status));
    }

    @MutationMapping("deleteAttachment")
    public boolean deleteAttachment(@Argument("id") Long id) {
        service.delete(id);
        return true;
    }

}
