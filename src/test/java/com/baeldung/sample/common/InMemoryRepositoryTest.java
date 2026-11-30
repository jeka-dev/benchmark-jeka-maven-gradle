package com.baeldung.sample.common;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class InMemoryRepositoryTest {

    record Item(Long id, String name) implements Identifiable {
    }

    static class ItemRepository extends InMemoryRepository<Item> {

        @Override
        protected Item withId(Item entity, Long id) {
            return new Item(id, entity.name());
        }

    }

    private ItemRepository repository;

    @BeforeEach
    void setUp() {
        repository = new ItemRepository();
    }

    @Test
    void saveAssignsSequentialIds() {
        assertThat(repository.save(new Item(null, "a")).id()).isEqualTo(1L);
        assertThat(repository.save(new Item(null, "b")).id()).isEqualTo(2L);
        assertThat(repository.count()).isEqualTo(2);
    }

    @Test
    void saveWithIdReplacesExistingEntity() {
        Item saved = repository.save(new Item(null, "a"));
        repository.save(new Item(saved.id(), "renamed"));
        assertThat(repository.findById(saved.id())).contains(new Item(saved.id(), "renamed"));
        assertThat(repository.count()).isEqualTo(1);
    }

    @Test
    void findByIdHandlesNullAndUnknownIds() {
        assertThat(repository.findById(null)).isEmpty();
        assertThat(repository.findById(42L)).isEmpty();
    }

    @Test
    void findAllIsOrderedById() {
        repository.save(new Item(null, "a"));
        repository.save(new Item(null, "b"));
        repository.save(new Item(null, "c"));
        assertThat(repository.findAll()).extracting(Item::name).containsExactly("a", "b", "c");
        assertThat(repository.findAll(item -> !item.name().equals("b"))).extracting(Item::name).containsExactly("a", "c");
    }

    @Test
    void existenceChecks() {
        Item saved = repository.save(new Item(null, "a"));
        assertThat(repository.existsById(saved.id())).isTrue();
        assertThat(repository.existsById(99L)).isFalse();
        assertThat(repository.existsById(null)).isFalse();
        assertThat(repository.anyMatch(item -> item.name().equals("a"))).isTrue();
        assertThat(repository.anyMatch(item -> item.name().equals("z"))).isFalse();
    }

    @Test
    void deleteRemovesEntities() {
        Item saved = repository.save(new Item(null, "a"));
        repository.save(new Item(null, "b"));
        assertThat(repository.deleteById(saved.id())).isTrue();
        assertThat(repository.deleteById(saved.id())).isFalse();
        assertThat(repository.deleteById(null)).isFalse();
        repository.deleteAll();
        assertThat(repository.count()).isZero();
    }

}
