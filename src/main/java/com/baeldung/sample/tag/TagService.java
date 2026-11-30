package com.baeldung.sample.tag;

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
public class TagService {

    private static final String RESOURCE = "Tag";

    private static final Map<String, Comparator<Tag>> SORT_FIELDS = sortFields();

    private final TagRepository repository;

    private final TagValidator validator;

    private final TagMapper mapper;

    private final Clock clock;

    public TagService(TagRepository repository, TagValidator validator, TagMapper mapper, Clock clock) {
        this.repository = repository;
        this.validator = validator;
        this.mapper = mapper;
        this.clock = clock;
    }

    public static Set<String> sortableFields() {
        return SORT_FIELDS.keySet();
    }

    public TagResponse create(TagCreateRequest request) {
        validator.validateCreate(request);
        if (repository.existsByLabelIgnoreCase(Strings.trimToNull(request.label()))) {
            throw new ConflictException("Tag with label '%s' already exists".formatted(request.label().trim()));
        }
        Instant now = clock.instant();
        Tag entity = new Tag(
                null,
                Strings.trimToNull(request.label()),
                Strings.trimToNull(request.color()),
                request.usageCount() != null ? request.usageCount() : 0L,
                TagStatus.initial(),
                now,
                now);
        return mapper.toResponse(repository.save(entity));
    }

    public TagResponse get(Long id) {
        return mapper.toResponse(find(id));
    }

    public TagResponse update(Long id, TagUpdateRequest request) {
        Tag current = find(id);
        if (current.status().isTerminal()) {
            throw new ConflictException("Tag %d is %s and can no longer be modified".formatted(id, current.status()));
        }
        validator.validateUpdate(request);
        String newLabel = Strings.trimToNull(request.label());
        if (newLabel != null && !newLabel.equalsIgnoreCase(current.label())
                && repository.existsByLabelIgnoreCase(newLabel)) {
            throw new ConflictException("Tag with label '%s' already exists".formatted(newLabel));
        }
        Tag updated = new Tag(
                current.id(),
                request.label() != null ? Strings.trimToNull(request.label()) : current.label(),
                request.color() != null ? Strings.trimToNull(request.color()) : current.color(),
                request.usageCount() != null ? request.usageCount() : current.usageCount(),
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

    public Page<TagResponse> search(TagSearchCriteria criteria, PageRequest pageRequest) {
        Comparator<Tag> comparator = Sorting.comparator(SORT_FIELDS, pageRequest);
        List<Tag> matching = repository.findAll(criteria::matches).stream()
                .sorted(comparator)
                .toList();
        return Page.of(matching, pageRequest).map(mapper::toResponse);
    }

    public TagResponse changeStatus(Long id, TagStatus target) {
        Tag current = find(id);
        if (!current.status().canTransitionTo(target)) {
            throw new ConflictException("Cannot change Tag %d from %s to %s".formatted(id, current.status(), target));
        }
        return mapper.toResponse(repository.save(current.withStatus(target, clock.instant())));
    }

    public TagStatistics statistics() {
        List<Tag> all = repository.findAll();
        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (TagStatus status : TagStatus.values()) {
            byStatus.put(status.name(), repository.countByStatus(status));
        }
        long usageCountTotal = all.stream().mapToLong(Tag::usageCount).sum();
        double usageCountAverage = all.stream().mapToLong(Tag::usageCount).average().orElse(0);
        return new TagStatistics(
                all.size(),
                byStatus,
                usageCountTotal,
                usageCountAverage);
    }

    private Tag find(Long id) {
        return repository.findById(id).orElseThrow(() -> new NotFoundException(RESOURCE, id));
    }

    private static Map<String, Comparator<Tag>> sortFields() {
        Map<String, Comparator<Tag>> fields = new LinkedHashMap<>();
        fields.put("id", Comparator.comparing(Tag::id));
        fields.put("status", Comparator.comparing(Tag::status));
        fields.put("createdAt", Comparator.comparing(Tag::createdAt));
        fields.put("updatedAt", Comparator.comparing(Tag::updatedAt));
        fields.put("label", Comparator.comparing(Tag::label, Comparator.nullsFirst(Comparator.<String>naturalOrder())));
        fields.put("color", Comparator.comparing(Tag::color, Comparator.nullsFirst(Comparator.<String>naturalOrder())));
        fields.put("usageCount", Comparator.comparing(Tag::usageCount, Comparator.nullsFirst(Comparator.<Long>naturalOrder())));
        return Collections.unmodifiableMap(fields);
    }

}
