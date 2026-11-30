package com.baeldung.sample.milestone;

import java.util.List;

import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

import com.baeldung.sample.common.PageRequest;

@Controller
public class MilestoneGraphQlController {

    private final MilestoneService service;

    public MilestoneGraphQlController(MilestoneService service) {
        this.service = service;
    }

    @QueryMapping("milestone")
    public MilestoneResponse milestone(@Argument("id") Long id) {
        return service.get(id);
    }

    @QueryMapping("milestones")
    public List<MilestoneResponse> milestones(@Argument("query") String query, @Argument("status") String status,
            @Argument("page") Integer page, @Argument("size") Integer size) {
        return service.search(MilestoneSearchCriteria.of(query, status), PageRequest.of(page, size, null, null)).content();
    }

    @MutationMapping("changeMilestoneStatus")
    public MilestoneResponse changeMilestoneStatus(@Argument("id") Long id, @Argument("status") String status) {
        return service.changeStatus(id, MilestoneStatus.parse(status));
    }

    @MutationMapping("deleteMilestone")
    public boolean deleteMilestone(@Argument("id") Long id) {
        service.delete(id);
        return true;
    }

}
