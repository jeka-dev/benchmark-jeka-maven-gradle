package com.baeldung.sample.project;

import java.math.BigDecimal;
import java.time.LocalDate;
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
public class ProjectService {

    private static final String RESOURCE = "Project";

    private static final Map<String, Comparator<Project>> SORT_FIELDS = sortFields();

    private final ProjectRepository repository;

    private final ProjectValidator validator;

    private final ProjectMapper mapper;

    private final Clock clock;

    public ProjectService(ProjectRepository repository, ProjectValidator validator, ProjectMapper mapper, Clock clock) {
        this.repository = repository;
        this.validator = validator;
        this.mapper = mapper;
        this.clock = clock;
    }

    public static Set<String> sortableFields() {
        return SORT_FIELDS.keySet();
    }

    public ProjectResponse create(ProjectCreateRequest request) {
        validator.validateCreate(request);
        if (repository.existsByNameIgnoreCase(Strings.trimToNull(request.name()))) {
            throw new ConflictException("Project with name '%s' already exists".formatted(request.name().trim()));
        }
        Instant now = clock.instant();
        Project entity = new Project(
                null,
                Strings.trimToNull(request.name()),
                Strings.trimToNull(request.description()),
                request.budget(),
                request.startDate(),
                request.endDate(),
                request.confidential() != null ? request.confidential() : false,
                ProjectStatus.initial(),
                now,
                now);
        return mapper.toResponse(repository.save(entity));
    }

    public ProjectResponse get(Long id) {
        return mapper.toResponse(find(id));
    }

    public ProjectResponse update(Long id, ProjectUpdateRequest request) {
        Project current = find(id);
        if (current.status().isTerminal()) {
            throw new ConflictException("Project %d is %s and can no longer be modified".formatted(id, current.status()));
        }
        validator.validateUpdate(request);
        String newName = Strings.trimToNull(request.name());
        if (newName != null && !newName.equalsIgnoreCase(current.name())
                && repository.existsByNameIgnoreCase(newName)) {
            throw new ConflictException("Project with name '%s' already exists".formatted(newName));
        }
        Project updated = new Project(
                current.id(),
                request.name() != null ? Strings.trimToNull(request.name()) : current.name(),
                request.description() != null ? Strings.trimToNull(request.description()) : current.description(),
                request.budget() != null ? request.budget() : current.budget(),
                request.startDate() != null ? request.startDate() : current.startDate(),
                request.endDate() != null ? request.endDate() : current.endDate(),
                request.confidential() != null ? request.confidential() : current.confidential(),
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

    public Page<ProjectResponse> search(ProjectSearchCriteria criteria, PageRequest pageRequest) {
        Comparator<Project> comparator = Sorting.comparator(SORT_FIELDS, pageRequest);
        List<Project> matching = repository.findAll(criteria::matches).stream()
                .sorted(comparator)
                .toList();
        return Page.of(matching, pageRequest).map(mapper::toResponse);
    }

    public ProjectResponse changeStatus(Long id, ProjectStatus target) {
        Project current = find(id);
        if (!current.status().canTransitionTo(target)) {
            throw new ConflictException("Cannot change Project %d from %s to %s".formatted(id, current.status(), target));
        }
        return mapper.toResponse(repository.save(current.withStatus(target, clock.instant())));
    }

    public ProjectStatistics statistics() {
        List<Project> all = repository.findAll();
        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (ProjectStatus status : ProjectStatus.values()) {
            byStatus.put(status.name(), repository.countByStatus(status));
        }
        BigDecimal budgetTotal = all.stream().map(Project::budget).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        long confidentialCount = all.stream().filter(Project::confidential).count();
        return new ProjectStatistics(
                all.size(),
                byStatus,
                budgetTotal,
                confidentialCount);
    }

    private Project find(Long id) {
        return repository.findById(id).orElseThrow(() -> new NotFoundException(RESOURCE, id));
    }

    private static Map<String, Comparator<Project>> sortFields() {
        Map<String, Comparator<Project>> fields = new LinkedHashMap<>();
        fields.put("id", Comparator.comparing(Project::id));
        fields.put("status", Comparator.comparing(Project::status));
        fields.put("createdAt", Comparator.comparing(Project::createdAt));
        fields.put("updatedAt", Comparator.comparing(Project::updatedAt));
        fields.put("name", Comparator.comparing(Project::name, Comparator.nullsFirst(Comparator.<String>naturalOrder())));
        fields.put("description", Comparator.comparing(Project::description, Comparator.nullsFirst(Comparator.<String>naturalOrder())));
        fields.put("budget", Comparator.comparing(Project::budget, Comparator.nullsFirst(Comparator.<BigDecimal>naturalOrder())));
        fields.put("startDate", Comparator.comparing(Project::startDate, Comparator.nullsFirst(Comparator.<LocalDate>naturalOrder())));
        fields.put("endDate", Comparator.comparing(Project::endDate, Comparator.nullsFirst(Comparator.<LocalDate>naturalOrder())));
        fields.put("confidential", Comparator.comparing(Project::confidential, Comparator.nullsFirst(Comparator.<Boolean>naturalOrder())));
        return Collections.unmodifiableMap(fields);
    }

}
