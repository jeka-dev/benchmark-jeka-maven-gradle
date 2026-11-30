package com.baeldung.sample.invoice;

import java.util.List;

import org.springframework.stereotype.Repository;

import com.baeldung.sample.common.InMemoryRepository;

@Repository
public class InvoiceRepository extends InMemoryRepository<Invoice> {

    @Override
    protected Invoice withId(Invoice entity, Long id) {
        return entity.withId(id);
    }

    public List<Invoice> findByStatus(InvoiceStatus status) {
        return findAll(entity -> entity.status() == status);
    }

    public long countByStatus(InvoiceStatus status) {
        return findByStatus(status).size();
    }

    public boolean existsByNumberIgnoreCase(String value) {
        return value != null && anyMatch(entity -> value.equalsIgnoreCase(entity.number()));
    }

}
