package com.baeldung.sample.member;

import java.util.List;

import org.springframework.stereotype.Repository;

import com.baeldung.sample.common.InMemoryRepository;

@Repository
public class MemberRepository extends InMemoryRepository<Member> {

    @Override
    protected Member withId(Member entity, Long id) {
        return entity.withId(id);
    }

    public List<Member> findByStatus(MemberStatus status) {
        return findAll(entity -> entity.status() == status);
    }

    public long countByStatus(MemberStatus status) {
        return findByStatus(status).size();
    }

    public boolean existsByEmailIgnoreCase(String value) {
        return value != null && anyMatch(entity -> value.equalsIgnoreCase(entity.email()));
    }

}
