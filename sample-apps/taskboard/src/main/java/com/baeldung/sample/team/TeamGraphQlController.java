package com.baeldung.sample.team;

import java.util.List;

import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

import com.baeldung.sample.common.PageRequest;

@Controller
public class TeamGraphQlController {

    private final TeamService service;

    public TeamGraphQlController(TeamService service) {
        this.service = service;
    }

    @QueryMapping("team")
    public TeamResponse team(@Argument("id") Long id) {
        return service.get(id);
    }

    @QueryMapping("teams")
    public List<TeamResponse> teams(@Argument("query") String query, @Argument("status") String status,
            @Argument("page") Integer page, @Argument("size") Integer size) {
        return service.search(TeamSearchCriteria.of(query, status), PageRequest.of(page, size, null, null)).content();
    }

    @MutationMapping("changeTeamStatus")
    public TeamResponse changeTeamStatus(@Argument("id") Long id, @Argument("status") String status) {
        return service.changeStatus(id, TeamStatus.parse(status));
    }

    @MutationMapping("deleteTeam")
    public boolean deleteTeam(@Argument("id") Long id) {
        service.delete(id);
        return true;
    }

}
