package org.sgt.ai.backend.smartfinance.codegroupteste.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.sgt.ai.backend.smartfinance.codegroupteste.dto.report.PortfolioReportResponse;
import org.sgt.ai.backend.smartfinance.codegroupteste.service.PortfolioReportService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/reports")
@Tag(name = "Relatorios", description = "Relatorio resumido do portfolio")
public class PortfolioReportController {

    private final PortfolioReportService portfolioReportService;

    public PortfolioReportController(PortfolioReportService portfolioReportService) {
        this.portfolioReportService = portfolioReportService;
    }

    @GetMapping("/portfolio")
    @Operation(summary = "Relatorio resumido: por status, duracao media (encerrados) e membros unicos")
    public PortfolioReportResponse portfolio() {
        return portfolioReportService.generate();
    }
}
