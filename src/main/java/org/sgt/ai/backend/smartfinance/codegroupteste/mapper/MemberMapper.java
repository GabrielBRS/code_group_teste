package org.sgt.ai.backend.smartfinance.codegroupteste.mapper;

import org.sgt.ai.backend.smartfinance.codegroupteste.domain.Member;
import org.sgt.ai.backend.smartfinance.codegroupteste.dto.member.MemberRequest;
import org.sgt.ai.backend.smartfinance.codegroupteste.dto.member.MemberResponse;
import org.springframework.stereotype.Component;

@Component
public class MemberMapper {

    public Member toEntity(MemberRequest request) {
        return new Member(request.name(), request.attribution());
    }

    public MemberResponse toResponse(Member member) {
        return new MemberResponse(member.getId(), member.getName(), member.getAttribution());
    }
}
