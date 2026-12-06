package com.baeldung.sample.attachment;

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
public class AttachmentService {

    private static final String RESOURCE = "Attachment";

    private static final Map<String, Comparator<Attachment>> SORT_FIELDS = sortFields();

    private final AttachmentRepository repository;

    private final AttachmentValidator validator;

    private final AttachmentMapper mapper;

    private final Clock clock;

    public AttachmentService(AttachmentRepository repository, AttachmentValidator validator, AttachmentMapper mapper, Clock clock) {
        this.repository = repository;
        this.validator = validator;
        this.mapper = mapper;
        this.clock = clock;
    }

    public static Set<String> sortableFields() {
        return SORT_FIELDS.keySet();
    }

    public AttachmentResponse create(AttachmentCreateRequest request) {
        validator.validateCreate(request);
        Instant now = clock.instant();
        Attachment entity = new Attachment(
                null,
                Strings.trimToNull(request.fileName()),
                Strings.trimToNull(request.contentType()),
                request.sizeBytes(),
                Strings.trimToNull(request.checksum()),
                request.publicLink() != null ? request.publicLink() : false,
                AttachmentStatus.initial(),
                now,
                now);
        return mapper.toResponse(repository.save(entity));
    }

    public AttachmentResponse get(Long id) {
        return mapper.toResponse(find(id));
    }

    public AttachmentResponse update(Long id, AttachmentUpdateRequest request) {
        Attachment current = find(id);
        if (current.status().isTerminal()) {
            throw new ConflictException("Attachment %d is %s and can no longer be modified".formatted(id, current.status()));
        }
        validator.validateUpdate(request);
        Attachment updated = new Attachment(
                current.id(),
                request.fileName() != null ? Strings.trimToNull(request.fileName()) : current.fileName(),
                request.contentType() != null ? Strings.trimToNull(request.contentType()) : current.contentType(),
                request.sizeBytes() != null ? request.sizeBytes() : current.sizeBytes(),
                request.checksum() != null ? Strings.trimToNull(request.checksum()) : current.checksum(),
                request.publicLink() != null ? request.publicLink() : current.publicLink(),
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

    public Page<AttachmentResponse> search(AttachmentSearchCriteria criteria, PageRequest pageRequest) {
        Comparator<Attachment> comparator = Sorting.comparator(SORT_FIELDS, pageRequest);
        List<Attachment> matching = repository.findAll(criteria::matches).stream()
                .sorted(comparator)
                .toList();
        return Page.of(matching, pageRequest).map(mapper::toResponse);
    }

    public AttachmentResponse changeStatus(Long id, AttachmentStatus target) {
        Attachment current = find(id);
        if (!current.status().canTransitionTo(target)) {
            throw new ConflictException("Cannot change Attachment %d from %s to %s".formatted(id, current.status(), target));
        }
        return mapper.toResponse(repository.save(current.withStatus(target, clock.instant())));
    }

    public AttachmentStatistics statistics() {
        List<Attachment> all = repository.findAll();
        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (AttachmentStatus status : AttachmentStatus.values()) {
            byStatus.put(status.name(), repository.countByStatus(status));
        }
        long sizeBytesTotal = all.stream().mapToLong(Attachment::sizeBytes).sum();
        double sizeBytesAverage = all.stream().mapToLong(Attachment::sizeBytes).average().orElse(0);
        long publicLinkCount = all.stream().filter(Attachment::publicLink).count();
        return new AttachmentStatistics(
                all.size(),
                byStatus,
                sizeBytesTotal,
                sizeBytesAverage,
                publicLinkCount);
    }

    private Attachment find(Long id) {
        return repository.findById(id).orElseThrow(() -> new NotFoundException(RESOURCE, id));
    }

    private static Map<String, Comparator<Attachment>> sortFields() {
        Map<String, Comparator<Attachment>> fields = new LinkedHashMap<>();
        fields.put("id", Comparator.comparing(Attachment::id));
        fields.put("status", Comparator.comparing(Attachment::status));
        fields.put("createdAt", Comparator.comparing(Attachment::createdAt));
        fields.put("updatedAt", Comparator.comparing(Attachment::updatedAt));
        fields.put("fileName", Comparator.comparing(Attachment::fileName, Comparator.nullsFirst(Comparator.<String>naturalOrder())));
        fields.put("contentType", Comparator.comparing(Attachment::contentType, Comparator.nullsFirst(Comparator.<String>naturalOrder())));
        fields.put("sizeBytes", Comparator.comparing(Attachment::sizeBytes, Comparator.nullsFirst(Comparator.<Long>naturalOrder())));
        fields.put("checksum", Comparator.comparing(Attachment::checksum, Comparator.nullsFirst(Comparator.<String>naturalOrder())));
        fields.put("publicLink", Comparator.comparing(Attachment::publicLink, Comparator.nullsFirst(Comparator.<Boolean>naturalOrder())));
        return Collections.unmodifiableMap(fields);
    }

}
