package com.baeldung.sample.common;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Predicate;

/**
 * Thread-safe, in-memory storage with sequence-generated identifiers.
 */
public abstract class InMemoryRepository<T extends Identifiable> {

    private final Map<Long, T> store = new ConcurrentHashMap<>();

    private final AtomicLong sequence = new AtomicLong();

    /**
     * Returns a copy of the given entity carrying the given identifier.
     */
    protected abstract T withId(T entity, Long id);

    public T save(T entity) {
        T saved = entity.id() == null ? withId(entity, sequence.incrementAndGet()) : entity;
        store.put(saved.id(), saved);
        return saved;
    }

    public Optional<T> findById(Long id) {
        return id == null ? Optional.empty() : Optional.ofNullable(store.get(id));
    }

    public List<T> findAll() {
        return store.values().stream()
                .sorted(Comparator.comparing(Identifiable::id))
                .toList();
    }

    public List<T> findAll(Predicate<T> filter) {
        return findAll().stream().filter(filter).toList();
    }

    public boolean anyMatch(Predicate<T> filter) {
        return store.values().stream().anyMatch(filter);
    }

    public boolean existsById(Long id) {
        return id != null && store.containsKey(id);
    }

    public boolean deleteById(Long id) {
        return id != null && store.remove(id) != null;
    }

    public long count() {
        return store.size();
    }

    public void deleteAll() {
        store.clear();
    }

}
