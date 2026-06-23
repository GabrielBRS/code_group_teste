package org.sgt.ai.backend.smartfinance.codegroupteste.dto.report;

import java.util.List;

/**
 * Relatorio resumido do portfolio:
 * - quantidade de projetos por status;
 * - total orcado por status;
 * - media de duracao (em dias) dos projetos encerrados;
 * - total de membros unicos alocados.
 */
public record PortfolioReportResponse(
        List<StatusSummary> summaryByStatus,
        double averageClosedDurationDays,
        long uniqueAllocatedMembers
) {
}
