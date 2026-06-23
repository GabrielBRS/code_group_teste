package org.sgt.ai.backend.smartfinance.codegroupteste.dto.member;

/** Representacao de leitura de um membro. */
public record MemberResponse(
        Long id,
        String name,
        String attribution
) {
}
