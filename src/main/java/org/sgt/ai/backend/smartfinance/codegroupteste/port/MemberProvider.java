package org.sgt.ai.backend.smartfinance.codegroupteste.port;

import org.sgt.ai.backend.smartfinance.codegroupteste.domain.Member;

import java.util.Collection;
import java.util.List;

/**
 * Porta de acesso a membros (Dependency Inversion).
 *
 * Os membros sao providos por uma API "externa" (mockada). O ProjectService
 * depende desta abstracao, e nao de uma implementacao concreta. A implementacao
 * padrao (MemberService) resolve em processo; trocar por um cliente REST/Feign
 * contra um servico real e uma mudanca isolada nesta unica costura.
 */
public interface MemberProvider {

    /** Retorna o membro pelo id ou lanca ResourceNotFoundException. */
    Member getById(Long id);

    /** Retorna os membros pelos ids, preservando validacao de existencia. */
    List<Member> getByIds(Collection<Long> ids);
}
