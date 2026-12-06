package com.baeldung.sample.member;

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
public class MemberService {

    private static final String RESOURCE = "Member";

    private static final Map<String, Comparator<Member>> SORT_FIELDS = sortFields();

    private final MemberRepository repository;

    private final MemberValidator validator;

    private final MemberMapper mapper;

    private final Clock clock;

    public MemberService(MemberRepository repository, MemberValidator validator, MemberMapper mapper, Clock clock) {
        this.repository = repository;
        this.validator = validator;
        this.mapper = mapper;
        this.clock = clock;
    }

    public static Set<String> sortableFields() {
        return SORT_FIELDS.keySet();
    }

    public MemberResponse create(MemberCreateRequest request) {
        validator.validateCreate(request);
        if (repository.existsByEmailIgnoreCase(Strings.trimToNull(request.email()))) {
            throw new ConflictException("Member with email '%s' already exists".formatted(request.email().trim()));
        }
        Instant now = clock.instant();
        Member entity = new Member(
                null,
                Strings.trimToNull(request.firstName()),
                Strings.trimToNull(request.lastName()),
                Strings.trimToNull(request.email()),
                Strings.trimToNull(request.phone()),
                request.seniority() != null ? request.seniority() : 0,
                request.admin() != null ? request.admin() : false,
                MemberStatus.initial(),
                now,
                now);
        return mapper.toResponse(repository.save(entity));
    }

    public MemberResponse get(Long id) {
        return mapper.toResponse(find(id));
    }

    public MemberResponse update(Long id, MemberUpdateRequest request) {
        Member current = find(id);
        if (current.status().isTerminal()) {
            throw new ConflictException("Member %d is %s and can no longer be modified".formatted(id, current.status()));
        }
        validator.validateUpdate(request);
        String newEmail = Strings.trimToNull(request.email());
        if (newEmail != null && !newEmail.equalsIgnoreCase(current.email())
                && repository.existsByEmailIgnoreCase(newEmail)) {
            throw new ConflictException("Member with email '%s' already exists".formatted(newEmail));
        }
        Member updated = new Member(
                current.id(),
                request.firstName() != null ? Strings.trimToNull(request.firstName()) : current.firstName(),
                request.lastName() != null ? Strings.trimToNull(request.lastName()) : current.lastName(),
                request.email() != null ? Strings.trimToNull(request.email()) : current.email(),
                request.phone() != null ? Strings.trimToNull(request.phone()) : current.phone(),
                request.seniority() != null ? request.seniority() : current.seniority(),
                request.admin() != null ? request.admin() : current.admin(),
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

    public Page<MemberResponse> search(MemberSearchCriteria criteria, PageRequest pageRequest) {
        Comparator<Member> comparator = Sorting.comparator(SORT_FIELDS, pageRequest);
        List<Member> matching = repository.findAll(criteria::matches).stream()
                .sorted(comparator)
                .toList();
        return Page.of(matching, pageRequest).map(mapper::toResponse);
    }

    public MemberResponse changeStatus(Long id, MemberStatus target) {
        Member current = find(id);
        if (!current.status().canTransitionTo(target)) {
            throw new ConflictException("Cannot change Member %d from %s to %s".formatted(id, current.status(), target));
        }
        return mapper.toResponse(repository.save(current.withStatus(target, clock.instant())));
    }

    public MemberStatistics statistics() {
        List<Member> all = repository.findAll();
        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (MemberStatus status : MemberStatus.values()) {
            byStatus.put(status.name(), repository.countByStatus(status));
        }
        long seniorityTotal = all.stream().mapToLong(Member::seniority).sum();
        double seniorityAverage = all.stream().mapToLong(Member::seniority).average().orElse(0);
        long adminCount = all.stream().filter(Member::admin).count();
        return new MemberStatistics(
                all.size(),
                byStatus,
                seniorityTotal,
                seniorityAverage,
                adminCount);
    }

    private Member find(Long id) {
        return repository.findById(id).orElseThrow(() -> new NotFoundException(RESOURCE, id));
    }

    private static Map<String, Comparator<Member>> sortFields() {
        Map<String, Comparator<Member>> fields = new LinkedHashMap<>();
        fields.put("id", Comparator.comparing(Member::id));
        fields.put("status", Comparator.comparing(Member::status));
        fields.put("createdAt", Comparator.comparing(Member::createdAt));
        fields.put("updatedAt", Comparator.comparing(Member::updatedAt));
        fields.put("firstName", Comparator.comparing(Member::firstName, Comparator.nullsFirst(Comparator.<String>naturalOrder())));
        fields.put("lastName", Comparator.comparing(Member::lastName, Comparator.nullsFirst(Comparator.<String>naturalOrder())));
        fields.put("email", Comparator.comparing(Member::email, Comparator.nullsFirst(Comparator.<String>naturalOrder())));
        fields.put("phone", Comparator.comparing(Member::phone, Comparator.nullsFirst(Comparator.<String>naturalOrder())));
        fields.put("seniority", Comparator.comparing(Member::seniority, Comparator.nullsFirst(Comparator.<Integer>naturalOrder())));
        fields.put("admin", Comparator.comparing(Member::admin, Comparator.nullsFirst(Comparator.<Boolean>naturalOrder())));
        return Collections.unmodifiableMap(fields);
    }

}
