package com.baeldung.sample.invoice;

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
public class InvoiceService {

    private static final String RESOURCE = "Invoice";

    private static final Map<String, Comparator<Invoice>> SORT_FIELDS = sortFields();

    private final InvoiceRepository repository;

    private final InvoiceValidator validator;

    private final InvoiceMapper mapper;

    private final Clock clock;

    public InvoiceService(InvoiceRepository repository, InvoiceValidator validator, InvoiceMapper mapper, Clock clock) {
        this.repository = repository;
        this.validator = validator;
        this.mapper = mapper;
        this.clock = clock;
    }

    public static Set<String> sortableFields() {
        return SORT_FIELDS.keySet();
    }

    public InvoiceResponse create(InvoiceCreateRequest request) {
        validator.validateCreate(request);
        if (repository.existsByNumberIgnoreCase(Strings.trimToNull(request.number()))) {
            throw new ConflictException("Invoice with number '%s' already exists".formatted(request.number().trim()));
        }
        Instant now = clock.instant();
        Invoice entity = new Invoice(
                null,
                Strings.trimToNull(request.number()),
                Strings.trimToNull(request.customerName()),
                request.amount(),
                request.taxRate(),
                request.issueDate(),
                request.dueDate(),
                request.paidOnline() != null ? request.paidOnline() : false,
                InvoiceStatus.initial(),
                now,
                now);
        return mapper.toResponse(repository.save(entity));
    }

    public InvoiceResponse get(Long id) {
        return mapper.toResponse(find(id));
    }

    public InvoiceResponse update(Long id, InvoiceUpdateRequest request) {
        Invoice current = find(id);
        if (current.status().isTerminal()) {
            throw new ConflictException("Invoice %d is %s and can no longer be modified".formatted(id, current.status()));
        }
        validator.validateUpdate(request);
        String newNumber = Strings.trimToNull(request.number());
        if (newNumber != null && !newNumber.equalsIgnoreCase(current.number())
                && repository.existsByNumberIgnoreCase(newNumber)) {
            throw new ConflictException("Invoice with number '%s' already exists".formatted(newNumber));
        }
        Invoice updated = new Invoice(
                current.id(),
                request.number() != null ? Strings.trimToNull(request.number()) : current.number(),
                request.customerName() != null ? Strings.trimToNull(request.customerName()) : current.customerName(),
                request.amount() != null ? request.amount() : current.amount(),
                request.taxRate() != null ? request.taxRate() : current.taxRate(),
                request.issueDate() != null ? request.issueDate() : current.issueDate(),
                request.dueDate() != null ? request.dueDate() : current.dueDate(),
                request.paidOnline() != null ? request.paidOnline() : current.paidOnline(),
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

    public Page<InvoiceResponse> search(InvoiceSearchCriteria criteria, PageRequest pageRequest) {
        Comparator<Invoice> comparator = Sorting.comparator(SORT_FIELDS, pageRequest);
        List<Invoice> matching = repository.findAll(criteria::matches).stream()
                .sorted(comparator)
                .toList();
        return Page.of(matching, pageRequest).map(mapper::toResponse);
    }

    public InvoiceResponse changeStatus(Long id, InvoiceStatus target) {
        Invoice current = find(id);
        if (!current.status().canTransitionTo(target)) {
            throw new ConflictException("Cannot change Invoice %d from %s to %s".formatted(id, current.status(), target));
        }
        return mapper.toResponse(repository.save(current.withStatus(target, clock.instant())));
    }

    public InvoiceStatistics statistics() {
        List<Invoice> all = repository.findAll();
        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (InvoiceStatus status : InvoiceStatus.values()) {
            byStatus.put(status.name(), repository.countByStatus(status));
        }
        BigDecimal amountTotal = all.stream().map(Invoice::amount).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal taxRateTotal = all.stream().map(Invoice::taxRate).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        long paidOnlineCount = all.stream().filter(Invoice::paidOnline).count();
        return new InvoiceStatistics(
                all.size(),
                byStatus,
                amountTotal,
                taxRateTotal,
                paidOnlineCount);
    }

    private Invoice find(Long id) {
        return repository.findById(id).orElseThrow(() -> new NotFoundException(RESOURCE, id));
    }

    private static Map<String, Comparator<Invoice>> sortFields() {
        Map<String, Comparator<Invoice>> fields = new LinkedHashMap<>();
        fields.put("id", Comparator.comparing(Invoice::id));
        fields.put("status", Comparator.comparing(Invoice::status));
        fields.put("createdAt", Comparator.comparing(Invoice::createdAt));
        fields.put("updatedAt", Comparator.comparing(Invoice::updatedAt));
        fields.put("number", Comparator.comparing(Invoice::number, Comparator.nullsFirst(Comparator.<String>naturalOrder())));
        fields.put("customerName", Comparator.comparing(Invoice::customerName, Comparator.nullsFirst(Comparator.<String>naturalOrder())));
        fields.put("amount", Comparator.comparing(Invoice::amount, Comparator.nullsFirst(Comparator.<BigDecimal>naturalOrder())));
        fields.put("taxRate", Comparator.comparing(Invoice::taxRate, Comparator.nullsFirst(Comparator.<BigDecimal>naturalOrder())));
        fields.put("issueDate", Comparator.comparing(Invoice::issueDate, Comparator.nullsFirst(Comparator.<LocalDate>naturalOrder())));
        fields.put("dueDate", Comparator.comparing(Invoice::dueDate, Comparator.nullsFirst(Comparator.<LocalDate>naturalOrder())));
        fields.put("paidOnline", Comparator.comparing(Invoice::paidOnline, Comparator.nullsFirst(Comparator.<Boolean>naturalOrder())));
        return Collections.unmodifiableMap(fields);
    }

}
