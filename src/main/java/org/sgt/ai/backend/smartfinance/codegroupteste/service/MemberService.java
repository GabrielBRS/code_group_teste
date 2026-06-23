package org.sgt.ai.backend.smartfinance.codegroupteste.service;

import org.sgt.ai.backend.smartfinance.codegroupteste.domain.Member;
import org.sgt.ai.backend.smartfinance.codegroupteste.dto.member.MemberRequest;
import org.sgt.ai.backend.smartfinance.codegroupteste.exception.ResourceNotFoundException;
import org.sgt.ai.backend.smartfinance.codegroupteste.mapper.MemberMapper;
import org.sgt.ai.backend.smartfinance.codegroupteste.port.MemberProvider;
import org.sgt.ai.backend.smartfinance.codegroupteste.repository.MemberRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;

/**
 * Backend da API (mockada) de membros e, ao mesmo tempo, implementacao da porta
 * MemberProvider consumida pelo dominio de projetos.
 */
@Service
public class MemberService implements MemberProvider {

    private final MemberRepository memberRepository;
    private final MemberMapper memberMapper;

    public MemberService(MemberRepository memberRepository, MemberMapper memberMapper) {
        this.memberRepository = memberRepository;
        this.memberMapper = memberMapper;
    }

    @Transactional
    public Member create(MemberRequest request) {
        return memberRepository.save(memberMapper.toEntity(request));
    }

    @Transactional(readOnly = true)
    public Page<Member> list(Pageable pageable) {
        return memberRepository.findAll(pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public Member getById(Long id) {
        return memberRepository.findById(id)
                .orElseThrow(() -> ResourceNotFoundException.of("Membro", id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Member> getByIds(Collection<Long> ids) {
        return ids.stream().map(this::getById).toList();
    }
}
