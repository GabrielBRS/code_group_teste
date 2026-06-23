package org.sgt.ai.backend.smartfinance.codegroupteste.dto.project;

import org.sgt.ai.backend.smartfinance.codegroupteste.domain.enums.ProjectStatus;
import org.sgt.ai.backend.smartfinance.codegroupteste.domain.enums.RiskLevel;
import org.sgt.ai.backend.smartfinance.codegroupteste.dto.member.MemberResponse;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Representacao de leitura de um projeto, com risco calculado dinamicamente. */
public record ProjectResponse(
        Long id,
        String name,
        LocalDate startDate,
        LocalDate expectedEndDate,
        LocalDate actualEndDate,
        BigDecimal totalBudget,
        String description,
        ProjectStatus status,
        RiskLevel riskLevel,
        MemberResponse manager,
        List<MemberResponse> members
) {
}
