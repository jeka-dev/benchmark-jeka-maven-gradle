package com.baeldung.sample.task;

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
public class TaskService {

    private static final String RESOURCE = "Task";

    private static final Map<String, Comparator<Task>> SORT_FIELDS = sortFields();

    private final TaskRepository repository;

    private final TaskValidator validator;

    private final TaskMapper mapper;

    private final Clock clock;

    public TaskService(TaskRepository repository, TaskValidator validator, TaskMapper mapper, Clock clock) {
        this.repository = repository;
        this.validator = validator;
        this.mapper = mapper;
        this.clock = clock;
    }

    public static Set<String> sortableFields() {
        return SORT_FIELDS.keySet();
    }

    public TaskResponse create(TaskCreateRequest request) {
        validator.validateCreate(request);
        Instant now = clock.instant();
        Task entity = new Task(
                null,
                Strings.trimToNull(request.title()),
                Strings.trimToNull(request.description()),
                request.priority(),
                request.estimatedHours() != null ? request.estimatedHours() : 0,
                request.dueDate(),
                request.flagged() != null ? request.flagged() : false,
                TaskStatus.initial(),
                now,
                now);
        return mapper.toResponse(repository.save(entity));
    }

    public TaskResponse get(Long id) {
        return mapper.toResponse(find(id));
    }

    public TaskResponse update(Long id, TaskUpdateRequest request) {
        Task current = find(id);
        if (current.status().isTerminal()) {
            throw new ConflictException("Task %d is %s and can no longer be modified".formatted(id, current.status()));
        }
        validator.validateUpdate(request);
        Task updated = new Task(
                current.id(),
                request.title() != null ? Strings.trimToNull(request.title()) : current.title(),
                request.description() != null ? Strings.trimToNull(request.description()) : current.description(),
                request.priority() != null ? request.priority() : current.priority(),
                request.estimatedHours() != null ? request.estimatedHours() : current.estimatedHours(),
                request.dueDate() != null ? request.dueDate() : current.dueDate(),
                request.flagged() != null ? request.flagged() : current.flagged(),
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

    public Page<TaskResponse> search(TaskSearchCriteria criteria, PageRequest pageRequest) {
        Comparator<Task> comparator = Sorting.comparator(SORT_FIELDS, pageRequest);
        List<Task> matching = repository.findAll(criteria::matches).stream()
                .sorted(comparator)
                .toList();
        return Page.of(matching, pageRequest).map(mapper::toResponse);
    }

    public TaskResponse changeStatus(Long id, TaskStatus target) {
        Task current = find(id);
        if (!current.status().canTransitionTo(target)) {
            throw new ConflictException("Cannot change Task %d from %s to %s".formatted(id, current.status(), target));
        }
        return mapper.toResponse(repository.save(current.withStatus(target, clock.instant())));
    }

    public TaskStatistics statistics() {
        List<Task> all = repository.findAll();
        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (TaskStatus status : TaskStatus.values()) {
            byStatus.put(status.name(), repository.countByStatus(status));
        }
        long priorityTotal = all.stream().mapToLong(Task::priority).sum();
        double priorityAverage = all.stream().mapToLong(Task::priority).average().orElse(0);
        long estimatedHoursTotal = all.stream().mapToLong(Task::estimatedHours).sum();
        double estimatedHoursAverage = all.stream().mapToLong(Task::estimatedHours).average().orElse(0);
        long flaggedCount = all.stream().filter(Task::flagged).count();
        return new TaskStatistics(
                all.size(),
                byStatus,
                priorityTotal,
                priorityAverage,
                estimatedHoursTotal,
                estimatedHoursAverage,
                flaggedCount);
    }

    private Task find(Long id) {
        return repository.findById(id).orElseThrow(() -> new NotFoundException(RESOURCE, id));
    }

    private static Map<String, Comparator<Task>> sortFields() {
        Map<String, Comparator<Task>> fields = new LinkedHashMap<>();
        fields.put("id", Comparator.comparing(Task::id));
        fields.put("status", Comparator.comparing(Task::status));
        fields.put("createdAt", Comparator.comparing(Task::createdAt));
        fields.put("updatedAt", Comparator.comparing(Task::updatedAt));
        fields.put("title", Comparator.comparing(Task::title, Comparator.nullsFirst(Comparator.<String>naturalOrder())));
        fields.put("description", Comparator.comparing(Task::description, Comparator.nullsFirst(Comparator.<String>naturalOrder())));
        fields.put("priority", Comparator.comparing(Task::priority, Comparator.nullsFirst(Comparator.<Integer>naturalOrder())));
        fields.put("estimatedHours", Comparator.comparing(Task::estimatedHours, Comparator.nullsFirst(Comparator.<Integer>naturalOrder())));
        fields.put("dueDate", Comparator.comparing(Task::dueDate, Comparator.nullsFirst(Comparator.<LocalDate>naturalOrder())));
        fields.put("flagged", Comparator.comparing(Task::flagged, Comparator.nullsFirst(Comparator.<Boolean>naturalOrder())));
        return Collections.unmodifiableMap(fields);
    }

}
