package org.sgt.ai.backend.smartfinance.codegroupteste.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class MemberTest {

    @Test
    @DisplayName("isFuncionario reconhece a atribuicao canonica")
    void recognizesCanonicalRole() {
        assertThat(new Member("Ana", "funcionario").isFuncionario()).isTrue();
    }

    @Test
    @DisplayName("isFuncionario e tolerante a acentos, caixa e espacos")
    void toleratesAccentsCaseAndSpaces() {
        assertThat(new Member("Ana", "Funcionário").isFuncionario()).isTrue();
        assertThat(new Member("Ana", "  FUNCIONARIO  ").isFuncionario()).isTrue();
        assertThat(new Member("Ana", "funcionário").isFuncionario()).isTrue();
    }

    @Test
    @DisplayName("isFuncionario rejeita outras atribuicoes e valores nulos")
    void rejectsOtherRoles() {
        assertThat(new Member("Ana", "terceirizado").isFuncionario()).isFalse();
        assertThat(new Member("Ana", "consultor").isFuncionario()).isFalse();
        assertThat(new Member("Ana", null).isFuncionario()).isFalse();
    }
}
