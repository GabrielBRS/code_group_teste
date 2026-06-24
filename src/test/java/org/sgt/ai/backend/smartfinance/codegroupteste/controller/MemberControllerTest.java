package org.sgt.ai.backend.smartfinance.codegroupteste.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

// AJUSTE: troque .domain por .entity/.model se for o caso no seu projeto.
import org.sgt.ai.backend.smartfinance.codegroupteste.domain.Member;
import org.sgt.ai.backend.smartfinance.codegroupteste.dto.member.MemberRequest;
import org.sgt.ai.backend.smartfinance.codegroupteste.dto.member.MemberResponse;
import org.sgt.ai.backend.smartfinance.codegroupteste.mapper.MemberMapper;
import org.sgt.ai.backend.smartfinance.codegroupteste.service.MemberService;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;

/**
 * Testes unitarios de {@link MemberController}.
 *
 * Estrategia: Mockito puro (sem @WebMvcTest / sem contexto Spring). O controller
 * apenas delega para o service e mapeia via mapper, entao o dominio/DTOs sao
 * tratados como caixas-pretas (mockados) para nao acoplar o teste as assinaturas
 * concretas dos records/entidade.
 *
 * Cobertura: exercita os 3 endpoints (create/list/getById) + o construtor (via
 * @InjectMocks). Como o controller nao possui ramos (if/else), a cobertura de
 * linhas e de branches do JaCoCo fica em 100% para esta classe.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("MemberController :: testes unitarios (Mockito puro)")
class MemberControllerTest {

    @Mock
    private MemberService memberService;

    @Mock
    private MemberMapper memberMapper;

    @InjectMocks
    private MemberController controller;

    private Member member;
    private MemberResponse response;

    @BeforeEach
    void setUp() {
        // Mockito 5+ (default no Spring Boot 4) usa o inline mock-maker, entao
        // mockar records final (MemberRequest/MemberResponse) funciona nativamente.
        member = mock(Member.class);
        response = mock(MemberResponse.class);
    }

    @Test
    @DisplayName("create() retorna 201 Created, com header Location e corpo mapeado")
    void create_deveRetornarCreatedComLocationECorpo() {
        MemberRequest request = mock(MemberRequest.class);
        UriComponentsBuilder uriBuilder = UriComponentsBuilder.fromUriString("http://localhost:8080");

        given(memberService.create(request)).willReturn(member);
        given(memberMapper.toResponse(member)).willReturn(response);
        given(response.id()).willReturn(1L);

        ResponseEntity<MemberResponse> result = controller.create(request, uriBuilder);

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(result.getBody()).isSameAs(response);
        assertThat(result.getHeaders().getLocation())
                .isEqualTo(URI.create("http://localhost:8080/api/v1/members/1"));

        verify(memberService).create(request);
        verify(memberMapper).toResponse(member);
        verifyNoMoreInteractions(memberService, memberMapper);
    }

    @Test
    @DisplayName("list() delega ao service e mapeia cada item da pagina")
    void list_deveRetornarPaginaMapeada() {
        Pageable pageable = PageRequest.of(0, 20);
        Page<Member> pagina = new PageImpl<>(List.of(member), pageable, 1);

        given(memberService.list(pageable)).willReturn(pagina);
        given(memberMapper.toResponse(member)).willReturn(response);

        Page<MemberResponse> result = controller.list(pageable);

        assertThat(result.getTotalElements()).isEqualTo(1);
        assertThat(result.getContent()).containsExactly(response);
        assertThat(result.getPageable()).isEqualTo(pageable);

        verify(memberService).list(pageable);
        verify(memberMapper).toResponse(member);
        verifyNoMoreInteractions(memberService, memberMapper);
    }

    @Test
    @DisplayName("getById() busca pelo id e devolve o response mapeado")
    void getById_deveRetornarMembroMapeado() {
        given(memberService.getById(1L)).willReturn(member);
        given(memberMapper.toResponse(member)).willReturn(response);

        MemberResponse result = controller.getById(1L);

        assertThat(result).isSameAs(response);

        verify(memberService).getById(1L);
        verify(memberMapper).toResponse(member);
        verifyNoMoreInteractions(memberService, memberMapper);
    }
}