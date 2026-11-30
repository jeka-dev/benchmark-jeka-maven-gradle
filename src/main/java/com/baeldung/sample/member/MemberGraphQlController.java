package com.baeldung.sample.member;

import java.util.List;

import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

import com.baeldung.sample.common.PageRequest;

@Controller
public class MemberGraphQlController {

    private final MemberService service;

    public MemberGraphQlController(MemberService service) {
        this.service = service;
    }

    @QueryMapping("member")
    public MemberResponse member(@Argument("id") Long id) {
        return service.get(id);
    }

    @QueryMapping("members")
    public List<MemberResponse> members(@Argument("query") String query, @Argument("status") String status,
            @Argument("page") Integer page, @Argument("size") Integer size) {
        return service.search(MemberSearchCriteria.of(query, status), PageRequest.of(page, size, null, null)).content();
    }

    @MutationMapping("changeMemberStatus")
    public MemberResponse changeMemberStatus(@Argument("id") Long id, @Argument("status") String status) {
        return service.changeStatus(id, MemberStatus.parse(status));
    }

    @MutationMapping("deleteMember")
    public boolean deleteMember(@Argument("id") Long id) {
        service.delete(id);
        return true;
    }

}
