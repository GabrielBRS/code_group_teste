package org.sgt.ai.backend.smartfinance.codegroupteste.dto.member;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/** Payload de criacao de membro na API (mockada) de membros. */
public record MemberRequest(

        @NotBlank(message = "O nome do membro e obrigatorio.")
        @Schema(example = "Maria Silva")
        String name,

        @NotBlank(message = "A atribuicao (cargo) do membro e obrigatoria.")
        @Schema(example = "funcionario",
                description = "Atribuicao/cargo. Apenas 'funcionario' pode ser alocado em projetos.")
        String attribution
) {
}
