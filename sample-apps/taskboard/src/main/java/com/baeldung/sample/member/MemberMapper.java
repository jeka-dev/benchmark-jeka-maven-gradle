package com.baeldung.sample.member;

import java.util.List;

import org.springframework.stereotype.Component;

@Component
public class MemberMapper {

    public MemberResponse toResponse(Member entity) {
        return new MemberResponse(
                entity.id(),
                entity.firstName(),
                entity.lastName(),
                entity.email(),
                entity.phone(),
                entity.seniority(),
                entity.admin(),
                entity.status().name(),
                entity.status().nextStatuses().stream().map(Enum::name).toList(),
                entity.createdAt(),
                entity.updatedAt());
    }

    public List<MemberResponse> toResponses(List<Member> entities) {
        return entities.stream().map(this::toResponse).toList();
    }

}
