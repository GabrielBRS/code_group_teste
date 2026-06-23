package org.sgt.ai.backend.smartfinance.codegroupteste.dto.project;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Payload de alocacao de membros. Define o conjunto de membros do projeto
 * (semantica de substituicao). Deve conter de 1 a 10 membros.
 */
public record MemberAllocationRequest(

        @NotEmpty(message = "Informe ao menos 1 membro para alocar.")
        @Size(min = 1, max = 10, message = "Um projeto deve ter entre 1 e 10 membros alocados.")
        List<Long> memberIds
) {
}
