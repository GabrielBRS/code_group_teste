package org.sgt.ai.backend.smartfinance.codegroupteste.service;

import org.sgt.ai.backend.smartfinance.codegroupteste.domain.Project;
import org.sgt.ai.backend.smartfinance.codegroupteste.domain.enums.ProjectStatus;
import org.sgt.ai.backend.smartfinance.codegroupteste.dto.report.PortfolioReportResponse;
import org.sgt.ai.backend.smartfinance.codegroupteste.dto.report.StatusSummary;
import org.sgt.ai.backend.smartfinance.codegroupteste.repository.ProjectRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Monta o relatorio resumido do portfolio.
 */
@Service
public class PortfolioReportService {

    private final ProjectRepository projectRepository;

    public PortfolioReportService(ProjectRepository projectRepository) {
        this.projectRepository = projectRepository;
    }

    @Transactional(readOnly = true)
    public PortfolioReportResponse generate() {
        List<StatusSummary> summaries = new ArrayList<>();
        for (Object[] row : projectRepository.aggregateByStatus()) {
            ProjectStatus status = (ProjectStatus) row[0];
            long count = ((Number) row[1]).longValue();
            BigDecimal totalBudget = (BigDecimal) row[2];
            summaries.add(new StatusSummary(status, count, totalBudget));
        }
        summaries.sort(Comparator.comparing(StatusSummary::status));

        double averageClosedDurationDays = computeAverageClosedDurationDays();
        long uniqueMembers = projectRepository.countDistinctAllocatedMembers();

        return new PortfolioReportResponse(summaries, averageClosedDurationDays, uniqueMembers);
    }

    private double computeAverageClosedDurationDays() {
        List<Project> closed = projectRepository.findClosedWithActualEnd();
        if (closed.isEmpty()) {
            return 0.0;
        }
        long totalDays = closed.stream()
                .mapToLong(p -> ChronoUnit.DAYS.between(p.getStartDate(), p.getActualEndDate()))
                .sum();
        return (double) totalDays / closed.size();
    }
}
