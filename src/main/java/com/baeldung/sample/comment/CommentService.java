package com.baeldung.sample.comment;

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
public class CommentService {

    private static final String RESOURCE = "Comment";

    private static final Map<String, Comparator<Comment>> SORT_FIELDS = sortFields();

    private final CommentRepository repository;

    private final CommentValidator validator;

    private final CommentMapper mapper;

    private final Clock clock;

    public CommentService(CommentRepository repository, CommentValidator validator, CommentMapper mapper, Clock clock) {
        this.repository = repository;
        this.validator = validator;
        this.mapper = mapper;
        this.clock = clock;
    }

    public static Set<String> sortableFields() {
        return SORT_FIELDS.keySet();
    }

    public CommentResponse create(CommentCreateRequest request) {
        validator.validateCreate(request);
        Instant now = clock.instant();
        Comment entity = new Comment(
                null,
                Strings.trimToNull(request.author()),
                Strings.trimToNull(request.content()),
                request.likes() != null ? request.likes() : 0,
                request.edited() != null ? request.edited() : false,
                CommentStatus.initial(),
                now,
                now);
        return mapper.toResponse(repository.save(entity));
    }

    public CommentResponse get(Long id) {
        return mapper.toResponse(find(id));
    }

    public CommentResponse update(Long id, CommentUpdateRequest request) {
        Comment current = find(id);
        if (current.status().isTerminal()) {
            throw new ConflictException("Comment %d is %s and can no longer be modified".formatted(id, current.status()));
        }
        validator.validateUpdate(request);
        Comment updated = new Comment(
                current.id(),
                request.author() != null ? Strings.trimToNull(request.author()) : current.author(),
                request.content() != null ? Strings.trimToNull(request.content()) : current.content(),
                request.likes() != null ? request.likes() : current.likes(),
                request.edited() != null ? request.edited() : current.edited(),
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

    public Page<CommentResponse> search(CommentSearchCriteria criteria, PageRequest pageRequest) {
        Comparator<Comment> comparator = Sorting.comparator(SORT_FIELDS, pageRequest);
        List<Comment> matching = repository.findAll(criteria::matches).stream()
                .sorted(comparator)
                .toList();
        return Page.of(matching, pageRequest).map(mapper::toResponse);
    }

    public CommentResponse changeStatus(Long id, CommentStatus target) {
        Comment current = find(id);
        if (!current.status().canTransitionTo(target)) {
            throw new ConflictException("Cannot change Comment %d from %s to %s".formatted(id, current.status(), target));
        }
        return mapper.toResponse(repository.save(current.withStatus(target, clock.instant())));
    }

    public CommentStatistics statistics() {
        List<Comment> all = repository.findAll();
        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (CommentStatus status : CommentStatus.values()) {
            byStatus.put(status.name(), repository.countByStatus(status));
        }
        long likesTotal = all.stream().mapToLong(Comment::likes).sum();
        double likesAverage = all.stream().mapToLong(Comment::likes).average().orElse(0);
        long editedCount = all.stream().filter(Comment::edited).count();
        return new CommentStatistics(
                all.size(),
                byStatus,
                likesTotal,
                likesAverage,
                editedCount);
    }

    private Comment find(Long id) {
        return repository.findById(id).orElseThrow(() -> new NotFoundException(RESOURCE, id));
    }

    private static Map<String, Comparator<Comment>> sortFields() {
        Map<String, Comparator<Comment>> fields = new LinkedHashMap<>();
        fields.put("id", Comparator.comparing(Comment::id));
        fields.put("status", Comparator.comparing(Comment::status));
        fields.put("createdAt", Comparator.comparing(Comment::createdAt));
        fields.put("updatedAt", Comparator.comparing(Comment::updatedAt));
        fields.put("author", Comparator.comparing(Comment::author, Comparator.nullsFirst(Comparator.<String>naturalOrder())));
        fields.put("content", Comparator.comparing(Comment::content, Comparator.nullsFirst(Comparator.<String>naturalOrder())));
        fields.put("likes", Comparator.comparing(Comment::likes, Comparator.nullsFirst(Comparator.<Integer>naturalOrder())));
        fields.put("edited", Comparator.comparing(Comment::edited, Comparator.nullsFirst(Comparator.<Boolean>naturalOrder())));
        return Collections.unmodifiableMap(fields);
    }

}
