package org.sgt.ai.backend.smartfinance.codegroupteste.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.sgt.ai.backend.smartfinance.codegroupteste.domain.Member;
import org.sgt.ai.backend.smartfinance.codegroupteste.dto.member.MemberRequest;
import org.sgt.ai.backend.smartfinance.codegroupteste.exception.ResourceNotFoundException;
import org.sgt.ai.backend.smartfinance.codegroupteste.mapper.MemberMapper;
import org.sgt.ai.backend.smartfinance.codegroupteste.repository.MemberRepository;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MemberServiceTest {

    @Mock
    private MemberRepository memberRepository;

    private final MemberMapper memberMapper = new MemberMapper();

    private MemberService service() {
        return new MemberService(memberRepository, memberMapper);
    }

    private Member member(Long id, String name, String attribution) {
        Member m = new Member(name, attribution);
        m.setId(id);
        return m;
    }

    @Test
    @DisplayName("create mapeia o request e persiste o membro")
    void createPersistsMember() {
        when(memberRepository.save(any(Member.class))).thenAnswer(inv -> {
            Member m = inv.getArgument(0);
            m.setId(1L);
            return m;
        });

        Member created = service().create(new MemberRequest("Maria", "funcionario"));

        assertThat(created.getId()).isEqualTo(1L);
        assertThat(created.getName()).isEqualTo("Maria");
        assertThat(created.getAttribution()).isEqualTo("funcionario");
    }

    @Test
    @DisplayName("getById retorna o membro existente")
    void getByIdReturnsMember() {
        when(memberRepository.findById(5L)).thenReturn(Optional.of(member(5L, "Joao", "funcionario")));

        Member found = service().getById(5L);

        assertThat(found.getId()).isEqualTo(5L);
    }

    @Test
    @DisplayName("getById lanca ResourceNotFound quando inexistente")
    void getByIdNotFound() {
        when(memberRepository.findById(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service().getById(404L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("getByIds resolve cada id na ordem informada")
    void getByIdsResolvesAll() {
        when(memberRepository.findById(1L)).thenReturn(Optional.of(member(1L, "A", "funcionario")));
        when(memberRepository.findById(2L)).thenReturn(Optional.of(member(2L, "B", "funcionario")));

        List<Member> members = service().getByIds(List.of(1L, 2L));

        assertThat(members).extracting(Member::getId).containsExactly(1L, 2L);
    }
}
