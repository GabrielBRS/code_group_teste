package org.sgt.ai.backend.smartfinance.codegroupteste.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

import org.sgt.ai.backend.smartfinance.codegroupteste.dto.member.MemberRequest;
import org.sgt.ai.backend.smartfinance.codegroupteste.dto.member.MemberResponse;
import org.sgt.ai.backend.smartfinance.codegroupteste.mapper.MemberMapper;
import org.sgt.ai.backend.smartfinance.codegroupteste.service.MemberService;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;

/**
 * API (mockada) de membros. Simula um servico externo responsavel por criar e
 * consultar membros. O cadastro de membros NAO e feito pelos endpoints de
 * projeto: e sempre por aqui.
 */
@RestController
@RequestMapping("/api/v1/members")
@Tag(name = "Membros (API externa mockada)",
        description = "Criacao e consulta de membros, enviando nome e atribuicao (cargo)")
public class MemberController {

    private final MemberService memberService;
    private final MemberMapper memberMapper;

    public MemberController(MemberService memberService, MemberMapper memberMapper) {
        this.memberService = memberService;
        this.memberMapper = memberMapper;
    }

    @PostMapping
    @Operation(summary = "Cria um membro (nome + atribuicao)")
    public ResponseEntity<MemberResponse> create(@Valid @RequestBody MemberRequest request,
                                                 UriComponentsBuilder uriBuilder) {
        MemberResponse response = memberMapper.toResponse(memberService.create(request));
        URI location = uriBuilder.path("/api/v1/members/{id}")
                .buildAndExpand(response.id()).toUri();
        return ResponseEntity.created(location).body(response);
    }

    @GetMapping
    @Operation(summary = "Lista membros com paginacao")
    public Page<MemberResponse> list(@ParameterObject Pageable pageable) {
        return memberService.list(pageable).map(memberMapper::toResponse);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulta um membro por id")
    public MemberResponse getById(@PathVariable Long id) {
        return memberMapper.toResponse(memberService.getById(id));
    }
}
