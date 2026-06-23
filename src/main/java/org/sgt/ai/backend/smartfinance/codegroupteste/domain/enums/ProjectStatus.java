package org.sgt.ai.backend.smartfinance.codegroupteste.domain.enums;

import java.util.List;
import java.util.Set;

/**
 * Status fixos do ciclo de vida de um projeto.
 *
 * Sequencia logica obrigatoria:
 * EM_ANALISE -> ANALISE_REALIZADA -> ANALISE_APROVADA -> INICIADO ->
 * PLANEJADO -> EM_ANDAMENTO -> ENCERRADO
 *
 * CANCELADO e uma excecao: pode ser aplicado a qualquer momento, desde que o
 * projeto ainda nao esteja em estado terminal (ENCERRADO ou CANCELADO).
 *
 * A transicao entre status nao pode pular etapas.
 */
public enum ProjectStatus {

    EM_ANALISE,
    ANALISE_REALIZADA,
    ANALISE_APROVADA,
    INICIADO,
    PLANEJADO,
    EM_ANDAMENTO,
    ENCERRADO,
    CANCELADO;

    /** Ordem linear do fluxo "feliz" (sem CANCELADO). */
    private static final List<ProjectStatus> SEQUENCE = List.of(
            EM_ANALISE,
            ANALISE_REALIZADA,
            ANALISE_APROVADA,
            INICIADO,
            PLANEJADO,
            EM_ANDAMENTO,
            ENCERRADO
    );

    /** Status que impedem a exclusao do projeto. */
    private static final Set<ProjectStatus> DELETION_BLOCKING = Set.of(
            INICIADO,
            EM_ANDAMENTO,
            ENCERRADO
    );

    /** Status considerados terminais (nao admitem novas transicoes). */
    public boolean isTerminal() {
        return this == ENCERRADO || this == CANCELADO;
    }

    /** Status inicial de qualquer projeto recem-criado. */
    public static ProjectStatus initial() {
        return EM_ANALISE;
    }

    /**
     * Indica se este status bloqueia a exclusao do projeto.
     * (iniciado, em andamento ou encerrado).
     */
    public boolean blocksDeletion() {
        return DELETION_BLOCKING.contains(this);
    }

    /**
     * Regra central de transicao de status.
     * - De um estado terminal nao se sai.
     * - CANCELADO pode ser alcancado a partir de qualquer estado nao terminal.
     * - Caso contrario, so e permitido avancar para o proximo passo imediato
     *   da sequencia (nao se pode pular etapas nem retroceder).
     */
    public boolean canTransitionTo(ProjectStatus target) {
        if (target == null || target == this) {
            return false;
        }
        if (this.isTerminal()) {
            return false;
        }
        if (target == CANCELADO) {
            return true;
        }
        int currentIndex = SEQUENCE.indexOf(this);
        int targetIndex = SEQUENCE.indexOf(target);
        if (currentIndex < 0 || targetIndex < 0) {
            return false;
        }
        return targetIndex == currentIndex + 1;
    }
}
