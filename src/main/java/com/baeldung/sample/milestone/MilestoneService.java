package com.baeldung.sample.milestone;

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
public class MilestoneService {

    private static final String RESOURCE = "Milestone";

    private static final Map<String, Comparator<Milestone>> SORT_FIELDS = sortFields();

    private final MilestoneRepository repository;

    private final MilestoneValidator validator;

    private final MilestoneMapper mapper;

    private final Clock clock;

    public MilestoneService(MilestoneRepository repository, MilestoneValidator validator, MilestoneMapper mapper, Clock clock) {
        this.repository = repository;
        this.validator = validator;
        this.mapper = mapper;
        this.clock = clock;
    }

    public static Set<String> sortableFields() {
        return SORT_FIELDS.keySet();
    }

    public MilestoneResponse create(MilestoneCreateRequest request) {
        validator.validateCreate(request);
        Instant now = clock.instant();
        Milestone entity = new Milestone(
                null,
                Strings.trimToNull(request.title()),
                Strings.trimToNull(request.description()),
                request.targetDate(),
                request.progress() != null ? request.progress() : 0,
                request.critical() != null ? request.critical() : false,
                MilestoneStatus.initial(),
                now,
                now);
        return mapper.toResponse(repository.save(entity));
    }

    public MilestoneResponse get(Long id) {
        return mapper.toResponse(find(id));
    }

    public MilestoneResponse update(Long id, MilestoneUpdateRequest request) {
        Milestone current = find(id);
        if (current.status().isTerminal()) {
            throw new ConflictException("Milestone %d is %s and can no longer be modified".formatted(id, current.status()));
        }
        validator.validateUpdate(request);
        Milestone updated = new Milestone(
                current.id(),
                request.title() != null ? Strings.trimToNull(request.title()) : current.title(),
                request.description() != null ? Strings.trimToNull(request.description()) : current.description(),
                request.targetDate() != null ? request.targetDate() : current.targetDate(),
                request.progress() != null ? request.progress() : current.progress(),
                request.critical() != null ? request.critical() : current.critical(),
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

    public Page<MilestoneResponse> search(MilestoneSearchCriteria criteria, PageRequest pageRequest) {
        Comparator<Milestone> comparator = Sorting.comparator(SORT_FIELDS, pageRequest);
        List<Milestone> matching = repository.findAll(criteria::matches).stream()
                .sorted(comparator)
                .toList();
        return Page.of(matching, pageRequest).map(mapper::toResponse);
    }

    public MilestoneResponse changeStatus(Long id, MilestoneStatus target) {
        Milestone current = find(id);
        if (!current.status().canTransitionTo(target)) {
            throw new ConflictException("Cannot change Milestone %d from %s to %s".formatted(id, current.status(), target));
        }
        return mapper.toResponse(repository.save(current.withStatus(target, clock.instant())));
    }

    public MilestoneStatistics statistics() {
        List<Milestone> all = repository.findAll();
        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (MilestoneStatus status : MilestoneStatus.values()) {
            byStatus.put(status.name(), repository.countByStatus(status));
        }
        long progressTotal = all.stream().mapToLong(Milestone::progress).sum();
        double progressAverage = all.stream().mapToLong(Milestone::progress).average().orElse(0);
        long criticalCount = all.stream().filter(Milestone::critical).count();
        return new MilestoneStatistics(
                all.size(),
                byStatus,
                progressTotal,
                progressAverage,
                criticalCount);
    }

    private Milestone find(Long id) {
        return repository.findById(id).orElseThrow(() -> new NotFoundException(RESOURCE, id));
    }

    private static Map<String, Comparator<Milestone>> sortFields() {
        Map<String, Comparator<Milestone>> fields = new LinkedHashMap<>();
        fields.put("id", Comparator.comparing(Milestone::id));
        fields.put("status", Comparator.comparing(Milestone::status));
        fields.put("createdAt", Comparator.comparing(Milestone::createdAt));
        fields.put("updatedAt", Comparator.comparing(Milestone::updatedAt));
        fields.put("title", Comparator.comparing(Milestone::title, Comparator.nullsFirst(Comparator.<String>naturalOrder())));
        fields.put("description", Comparator.comparing(Milestone::description, Comparator.nullsFirst(Comparator.<String>naturalOrder())));
        fields.put("targetDate", Comparator.comparing(Milestone::targetDate, Comparator.nullsFirst(Comparator.<LocalDate>naturalOrder())));
        fields.put("progress", Comparator.comparing(Milestone::progress, Comparator.nullsFirst(Comparator.<Integer>naturalOrder())));
        fields.put("critical", Comparator.comparing(Milestone::critical, Comparator.nullsFirst(Comparator.<Boolean>naturalOrder())));
        return Collections.unmodifiableMap(fields);
    }

}
