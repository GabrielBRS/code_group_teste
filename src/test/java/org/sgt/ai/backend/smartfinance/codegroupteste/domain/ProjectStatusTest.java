package org.sgt.ai.backend.smartfinance.codegroupteste.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.sgt.ai.backend.smartfinance.codegroupteste.domain.enums.ProjectStatus;

import static org.assertj.core.api.Assertions.assertThat;

class ProjectStatusTest {

    @Test
    @DisplayName("status inicial deve ser EM_ANALISE")
    void initialStatusIsEmAnalise() {
        assertThat(ProjectStatus.initial()).isEqualTo(ProjectStatus.EM_ANALISE);
    }

    @Test
    @DisplayName("ENCERRADO e CANCELADO sao terminais; os demais nao")
    void terminalStatuses() {
        assertThat(ProjectStatus.ENCERRADO.isTerminal()).isTrue();
        assertThat(ProjectStatus.CANCELADO.isTerminal()).isTrue();
        assertThat(ProjectStatus.EM_ANALISE.isTerminal()).isFalse();
        assertThat(ProjectStatus.EM_ANDAMENTO.isTerminal()).isFalse();
    }

    @Test
    @DisplayName("apenas INICIADO, EM_ANDAMENTO e ENCERRADO bloqueiam exclusao")
    void deletionBlockingStatuses() {
        assertThat(ProjectStatus.INICIADO.blocksDeletion()).isTrue();
        assertThat(ProjectStatus.EM_ANDAMENTO.blocksDeletion()).isTrue();
        assertThat(ProjectStatus.ENCERRADO.blocksDeletion()).isTrue();

        assertThat(ProjectStatus.EM_ANALISE.blocksDeletion()).isFalse();
        assertThat(ProjectStatus.ANALISE_REALIZADA.blocksDeletion()).isFalse();
        assertThat(ProjectStatus.ANALISE_APROVADA.blocksDeletion()).isFalse();
        assertThat(ProjectStatus.PLANEJADO.blocksDeletion()).isFalse();
        assertThat(ProjectStatus.CANCELADO.blocksDeletion()).isFalse();
    }

    @Test
    @DisplayName("avanco de uma etapa por vez e permitido em toda a sequencia")
    void allowsSingleStepForward() {
        assertThat(ProjectStatus.EM_ANALISE.canTransitionTo(ProjectStatus.ANALISE_REALIZADA)).isTrue();
        assertThat(ProjectStatus.ANALISE_REALIZADA.canTransitionTo(ProjectStatus.ANALISE_APROVADA)).isTrue();
        assertThat(ProjectStatus.ANALISE_APROVADA.canTransitionTo(ProjectStatus.INICIADO)).isTrue();
        assertThat(ProjectStatus.INICIADO.canTransitionTo(ProjectStatus.PLANEJADO)).isTrue();
        assertThat(ProjectStatus.PLANEJADO.canTransitionTo(ProjectStatus.EM_ANDAMENTO)).isTrue();
        assertThat(ProjectStatus.EM_ANDAMENTO.canTransitionTo(ProjectStatus.ENCERRADO)).isTrue();
    }

    @Test
    @DisplayName("nao e permitido pular etapas")
    void forbidsSkippingSteps() {
        assertThat(ProjectStatus.EM_ANALISE.canTransitionTo(ProjectStatus.ANALISE_APROVADA)).isFalse();
        assertThat(ProjectStatus.EM_ANALISE.canTransitionTo(ProjectStatus.INICIADO)).isFalse();
        assertThat(ProjectStatus.ANALISE_APROVADA.canTransitionTo(ProjectStatus.EM_ANDAMENTO)).isFalse();
    }

    @Test
    @DisplayName("nao e permitido retroceder")
    void forbidsGoingBackwards() {
        assertThat(ProjectStatus.INICIADO.canTransitionTo(ProjectStatus.ANALISE_APROVADA)).isFalse();
        assertThat(ProjectStatus.EM_ANDAMENTO.canTransitionTo(ProjectStatus.PLANEJADO)).isFalse();
    }

    @Test
    @DisplayName("CANCELADO pode ser alcancado a partir de qualquer estado nao terminal")
    void cancelFromAnyNonTerminal() {
        assertThat(ProjectStatus.EM_ANALISE.canTransitionTo(ProjectStatus.CANCELADO)).isTrue();
        assertThat(ProjectStatus.ANALISE_REALIZADA.canTransitionTo(ProjectStatus.CANCELADO)).isTrue();
        assertThat(ProjectStatus.INICIADO.canTransitionTo(ProjectStatus.CANCELADO)).isTrue();
        assertThat(ProjectStatus.EM_ANDAMENTO.canTransitionTo(ProjectStatus.CANCELADO)).isTrue();
    }

    @Test
    @DisplayName("de um estado terminal nao se sai")
    void noTransitionFromTerminal() {
        assertThat(ProjectStatus.ENCERRADO.canTransitionTo(ProjectStatus.CANCELADO)).isFalse();
        assertThat(ProjectStatus.ENCERRADO.canTransitionTo(ProjectStatus.EM_ANDAMENTO)).isFalse();
        assertThat(ProjectStatus.CANCELADO.canTransitionTo(ProjectStatus.EM_ANALISE)).isFalse();
    }

    @Test
    @DisplayName("transicao para o mesmo status ou nulo e invalida")
    void rejectsSelfAndNull() {
        assertThat(ProjectStatus.EM_ANALISE.canTransitionTo(ProjectStatus.EM_ANALISE)).isFalse();
        assertThat(ProjectStatus.EM_ANALISE.canTransitionTo(null)).isFalse();
    }
}
