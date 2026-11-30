package com.baeldung.sample.notification;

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
public class NotificationService {

    private static final String RESOURCE = "Notification";

    private static final Map<String, Comparator<Notification>> SORT_FIELDS = sortFields();

    private final NotificationRepository repository;

    private final NotificationValidator validator;

    private final NotificationMapper mapper;

    private final Clock clock;

    public NotificationService(NotificationRepository repository, NotificationValidator validator, NotificationMapper mapper, Clock clock) {
        this.repository = repository;
        this.validator = validator;
        this.mapper = mapper;
        this.clock = clock;
    }

    public static Set<String> sortableFields() {
        return SORT_FIELDS.keySet();
    }

    public NotificationResponse create(NotificationCreateRequest request) {
        validator.validateCreate(request);
        Instant now = clock.instant();
        Notification entity = new Notification(
                null,
                Strings.trimToNull(request.recipient()),
                Strings.trimToNull(request.subject()),
                Strings.trimToNull(request.body()),
                request.retries() != null ? request.retries() : 0,
                request.urgent() != null ? request.urgent() : false,
                NotificationStatus.initial(),
                now,
                now);
        return mapper.toResponse(repository.save(entity));
    }

    public NotificationResponse get(Long id) {
        return mapper.toResponse(find(id));
    }

    public NotificationResponse update(Long id, NotificationUpdateRequest request) {
        Notification current = find(id);
        if (current.status().isTerminal()) {
            throw new ConflictException("Notification %d is %s and can no longer be modified".formatted(id, current.status()));
        }
        validator.validateUpdate(request);
        Notification updated = new Notification(
                current.id(),
                request.recipient() != null ? Strings.trimToNull(request.recipient()) : current.recipient(),
                request.subject() != null ? Strings.trimToNull(request.subject()) : current.subject(),
                request.body() != null ? Strings.trimToNull(request.body()) : current.body(),
                request.retries() != null ? request.retries() : current.retries(),
                request.urgent() != null ? request.urgent() : current.urgent(),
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

    public Page<NotificationResponse> search(NotificationSearchCriteria criteria, PageRequest pageRequest) {
        Comparator<Notification> comparator = Sorting.comparator(SORT_FIELDS, pageRequest);
        List<Notification> matching = repository.findAll(criteria::matches).stream()
                .sorted(comparator)
                .toList();
        return Page.of(matching, pageRequest).map(mapper::toResponse);
    }

    public NotificationResponse changeStatus(Long id, NotificationStatus target) {
        Notification current = find(id);
        if (!current.status().canTransitionTo(target)) {
            throw new ConflictException("Cannot change Notification %d from %s to %s".formatted(id, current.status(), target));
        }
        return mapper.toResponse(repository.save(current.withStatus(target, clock.instant())));
    }

    public NotificationStatistics statistics() {
        List<Notification> all = repository.findAll();
        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (NotificationStatus status : NotificationStatus.values()) {
            byStatus.put(status.name(), repository.countByStatus(status));
        }
        long retriesTotal = all.stream().mapToLong(Notification::retries).sum();
        double retriesAverage = all.stream().mapToLong(Notification::retries).average().orElse(0);
        long urgentCount = all.stream().filter(Notification::urgent).count();
        return new NotificationStatistics(
                all.size(),
                byStatus,
                retriesTotal,
                retriesAverage,
                urgentCount);
    }

    private Notification find(Long id) {
        return repository.findById(id).orElseThrow(() -> new NotFoundException(RESOURCE, id));
    }

    private static Map<String, Comparator<Notification>> sortFields() {
        Map<String, Comparator<Notification>> fields = new LinkedHashMap<>();
        fields.put("id", Comparator.comparing(Notification::id));
        fields.put("status", Comparator.comparing(Notification::status));
        fields.put("createdAt", Comparator.comparing(Notification::createdAt));
        fields.put("updatedAt", Comparator.comparing(Notification::updatedAt));
        fields.put("recipient", Comparator.comparing(Notification::recipient, Comparator.nullsFirst(Comparator.<String>naturalOrder())));
        fields.put("subject", Comparator.comparing(Notification::subject, Comparator.nullsFirst(Comparator.<String>naturalOrder())));
        fields.put("body", Comparator.comparing(Notification::body, Comparator.nullsFirst(Comparator.<String>naturalOrder())));
        fields.put("retries", Comparator.comparing(Notification::retries, Comparator.nullsFirst(Comparator.<Integer>naturalOrder())));
        fields.put("urgent", Comparator.comparing(Notification::urgent, Comparator.nullsFirst(Comparator.<Boolean>naturalOrder())));
        return Collections.unmodifiableMap(fields);
    }

}
