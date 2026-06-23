package org.sgt.ai.backend.smartfinance.codegroupteste.dto.project;

import org.sgt.ai.backend.smartfinance.codegroupteste.domain.enums.ProjectStatus;

import java.math.BigDecimal;

/** Criterios opcionais de filtro para a listagem paginada de projetos. */
public record ProjectFilter(
        String name,
        ProjectStatus status,
        Long managerId,
        BigDecimal minBudget,
        BigDecimal maxBudget
) {
}
