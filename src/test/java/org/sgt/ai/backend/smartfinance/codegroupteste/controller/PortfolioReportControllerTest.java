package org.sgt.ai.backend.smartfinance.codegroupteste.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.sgt.ai.backend.smartfinance.codegroupteste.dto.report.PortfolioReportResponse;
import org.sgt.ai.backend.smartfinance.codegroupteste.service.PortfolioReportService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;

/**
 * Testes unitarios de {@link PortfolioReportController}.
 *
 * Estrategia: Mockito puro, sem contexto Spring. O controller apenas delega
 * para {@link PortfolioReportService#generate()} e repassa o resultado, entao
 * o DTO de resposta e tratado como caixa-preta (mockado).
 *
 * Cobertura: o unico endpoint (portfolio) + o construtor (via @InjectMocks).
 * Sem ramos no controller -> 100% de linhas e branches no JaCoCo.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("PortfolioReportController :: testes unitarios (Mockito puro)")
class PortfolioReportControllerTest {

    @Mock
    private PortfolioReportService portfolioReportService;

    @InjectMocks
    private PortfolioReportController controller;

    private PortfolioReportResponse report;

    @BeforeEach
    void setUp() {
        report = mock(PortfolioReportResponse.class);
    }

    @Test
    @DisplayName("portfolio() delega ao service e devolve o relatorio gerado")
    void portfolio_deveRetornarRelatorioGerado() {
        given(portfolioReportService.generate()).willReturn(report);

        PortfolioReportResponse result = controller.portfolio();

        assertThat(result).isSameAs(report);

        verify(portfolioReportService).generate();
        verifyNoMoreInteractions(portfolioReportService);
    }
}