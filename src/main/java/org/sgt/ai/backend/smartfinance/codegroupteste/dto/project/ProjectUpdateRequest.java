package org.sgt.ai.backend.smartfinance.codegroupteste.dto.project;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Payload de atualizacao de dados do projeto. Status e alterado por endpoint
 * dedicado; data real de termino e gerenciada pelo fluxo de encerramento.
 */
public record ProjectUpdateRequest(

        @NotBlank(message = "O nome do projeto e obrigatorio.")
        String name,

        @NotNull(message = "A data de inicio e obrigatoria.")
        LocalDate startDate,

        @NotNull(message = "A previsao de termino e obrigatoria.")
        LocalDate expectedEndDate,

        @NotNull(message = "O orcamento total e obrigatorio.")
        @DecimalMin(value = "0.0", inclusive = false,
                message = "O orcamento total deve ser positivo.")
        BigDecimal totalBudget,

        String description,

        @NotNull(message = "O gerente responsavel (managerId) e obrigatorio.")
        Long managerId
) {
}
