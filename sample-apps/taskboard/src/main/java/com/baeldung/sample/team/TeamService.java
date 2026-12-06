package com.baeldung.sample.team;

import java.time.Clock;
import java.time.Instant;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.springframework.stereotype.Service;

import com.baeldung.sample.common.ConflictException;
import com.baeldung.sample.common.NotFoundException;
import com.baeldung.sample.common.Page;
import com.baeldung.sample.common.PageRequest;
import com.baeldung.sample.common.Sorting;
import com.baeldung.sample.common.Strings;

@Service
public class TeamService {

    private static final String RESOURCE = "Team";

    private static final Map<String, Comparator<Team>> SORT_FIELDS = sortFields();

    private final TeamRepository repository;

    private final TeamValidator validator;

    private final TeamMapper mapper;

    private final Clock clock;

    public TeamService(TeamRepository repository, TeamValidator validator, TeamMapper mapper, Clock clock) {
        this.repository = repository;
        this.validator = validator;
        this.mapper = mapper;
        this.clock = clock;
    }

    public static Set<String> sortableFields() {
        return SORT_FIELDS.keySet();
    }

    public TeamResponse create(TeamCreateRequest request) {
        validator.validateCreate(request);
        if (repository.existsByNameIgnoreCase(Strings.trimToNull(request.name()))) {
            throw new ConflictException("Team with name '%s' already exists".formatted(request.name().trim()));
        }
        Instant now = clock.instant();
        Team entity = new Team(
                null,
                Strings.trimToNull(request.name()),
                Strings.trimToNull(request.description()),
                request.maxMembers(),
                request.remote() != null ? request.remote() : false,
                TeamStatus.initial(),
                now,
                now);
        return mapper.toResponse(repository.save(entity));
    }

    public TeamResponse get(Long id) {
        return mapper.toResponse(find(id));
    }

    public TeamResponse update(Long id, TeamUpdateRequest request) {
        Team current = find(id);
        if (current.status().isTerminal()) {
            throw new ConflictException("Team %d is %s and can no longer be modified".formatted(id, current.status()));
        }
        validator.validateUpdate(request);
        String newName = Strings.trimToNull(request.name());
        if (newName != null && !newName.equalsIgnoreCase(current.name())
                && repository.existsByNameIgnoreCase(newName)) {
            throw new ConflictException("Team with name '%s' already exists".formatted(newName));
        }
        Team updated = new Team(
                current.id(),
                request.name() != null ? Strings.trimToNull(request.name()) : current.name(),
                request.description() != null ? Strings.trimToNull(request.description()) : current.description(),
                request.maxMembers() != null ? request.maxMembers() : current.maxMembers(),
                request.remote() != null ? request.remote() : current.remote(),
                current.status(),
                current.createdAt(),
                clock.instant());
        return mapper.toResponse(repository.save(updated));
    }

    public void delete(Long id) {
        if (!repository.deleteById(id)) {
            throw new NotFoundException(RESOURCE, id);
        }
    }

    public Page<TeamResponse> search(TeamSearchCriteria criteria, PageRequest pageRequest) {
        Comparator<Team> comparator = Sorting.comparator(SORT_FIELDS, pageRequest);
        List<Team> matching = repository.findAll(criteria::matches).stream()
                .sorted(comparator)
                .toList();
        return Page.of(matching, pageRequest).map(mapper::toResponse);
    }

    public TeamResponse changeStatus(Long id, TeamStatus target) {
        Team current = find(id);
        if (!current.status().canTransitionTo(target)) {
            throw new ConflictException("Cannot change Team %d from %s to %s".formatted(id, current.status(), target));
        }
        return mapper.toResponse(repository.save(current.withStatus(target, clock.instant())));
    }

    public TeamStatistics statistics() {
        List<Team> all = repository.findAll();
        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (TeamStatus status : TeamStatus.values()) {
            byStatus.put(status.name(), repository.countByStatus(status));
        }
        long maxMembersTotal = all.stream().mapToLong(Team::maxMembers).sum();
        double maxMembersAverage = all.stream().mapToLong(Team::maxMembers).average().orElse(0);
        long remoteCount = all.stream().filter(Team::remote).count();
        return new TeamStatistics(
                all.size(),
                byStatus,
                maxMembersTotal,
                maxMembersAverage,
                remoteCount);
    }

    private Team find(Long id) {
        return repository.findById(id).orElseThrow(() -> new NotFoundException(RESOURCE, id));
    }

    private static Map<String, Comparator<Team>> sortFields() {
        Map<String, Comparator<Team>> fields = new LinkedHashMap<>();
        fields.put("id", Comparator.comparing(Team::id));
        fields.put("status", Comparator.comparing(Team::status));
        fields.put("createdAt", Comparator.comparing(Team::createdAt));
        fields.put("updatedAt", Comparator.comparing(Team::updatedAt));
        fields.put("name", Comparator.comparing(Team::name, Comparator.nullsFirst(Comparator.<String>naturalOrder())));
        fields.put("description", Comparator.comparing(Team::description, Comparator.nullsFirst(Comparator.<String>naturalOrder())));
        fields.put("maxMembers", Comparator.comparing(Team::maxMembers, Comparator.nullsFirst(Comparator.<Integer>naturalOrder())));
        fields.put("remote", Comparator.comparing(Team::remote, Comparator.nullsFirst(Comparator.<Boolean>naturalOrder())));
        return Collections.unmodifiableMap(fields);
    }

}
