package org.sgt.ai.backend.smartfinance.codegroupteste.dto.report;

import org.sgt.ai.backend.smartfinance.codegroupteste.domain.enums.ProjectStatus;

import java.math.BigDecimal;

/** Resumo agregado por status: quantidade e total orcado. */
public record StatusSummary(
        ProjectStatus status,
        long projectCount,
        BigDecimal totalBudget
) {
}
