package org.sgt.ai.backend.smartfinance.codegroupteste.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.sgt.ai.backend.smartfinance.codegroupteste.domain.Project;
import org.sgt.ai.backend.smartfinance.codegroupteste.domain.enums.ProjectStatus;
import org.sgt.ai.backend.smartfinance.codegroupteste.dto.report.PortfolioReportResponse;
import org.sgt.ai.backend.smartfinance.codegroupteste.repository.ProjectRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PortfolioReportServiceTest {

    @Mock
    private ProjectRepository projectRepository;

    @InjectMocks
    private PortfolioReportService reportService;

    private Project closedProject(LocalDate start, LocalDate actualEnd) {
        Project p = new Project();
        p.setStartDate(start);
        p.setActualEndDate(actualEnd);
        p.setStatus(ProjectStatus.ENCERRADO);
        return p;
    }

    @Test
    @DisplayName("relatorio agrega status, soma orcamento e calcula media de duracao")
    void generatesReport() {
        List<Object[]> aggregated = List.of(
                new Object[]{ProjectStatus.EM_ANDAMENTO, 2L, new BigDecimal("300000")},
                new Object[]{ProjectStatus.ENCERRADO, 1L, new BigDecimal("100000")}
        );
        when(projectRepository.aggregateByStatus()).thenReturn(aggregated);
        when(projectRepository.findClosedWithActualEnd()).thenReturn(List.of(
                closedProject(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 11)), // 10 dias
                closedProject(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 21))  // 20 dias
        ));
        when(projectRepository.countDistinctAllocatedMembers()).thenReturn(7L);

        PortfolioReportResponse report = reportService.generate();

        assertThat(report.summaryByStatus()).hasSize(2);
        assertThat(report.averageClosedDurationDays()).isEqualTo(15.0); // (10+20)/2
        assertThat(report.uniqueAllocatedMembers()).isEqualTo(7L);
    }

    @Test
    @DisplayName("media de duracao e zero quando nao ha projetos encerrados")
    void zeroAverageWhenNoClosed() {
        when(projectRepository.aggregateByStatus()).thenReturn(List.of());
        when(projectRepository.findClosedWithActualEnd()).thenReturn(List.of());
        when(projectRepository.countDistinctAllocatedMembers()).thenReturn(0L);

        PortfolioReportResponse report = reportService.generate();

        assertThat(report.summaryByStatus()).isEmpty();
        assertThat(report.averageClosedDurationDays()).isZero();
        assertThat(report.uniqueAllocatedMembers()).isZero();
    }

    @Test
    @DisplayName("resumos sao ordenados por status")
    void summariesSortedByStatus() {
        List<Object[]> aggregated = List.of(
                new Object[]{ProjectStatus.ENCERRADO, 1L, new BigDecimal("100000")},
                new Object[]{ProjectStatus.EM_ANALISE, 3L, new BigDecimal("50000")}
        );
        when(projectRepository.aggregateByStatus()).thenReturn(aggregated);
        when(projectRepository.findClosedWithActualEnd()).thenReturn(List.of());
        when(projectRepository.countDistinctAllocatedMembers()).thenReturn(0L);

        PortfolioReportResponse report = reportService.generate();

        assertThat(report.summaryByStatus().get(0).status()).isEqualTo(ProjectStatus.EM_ANALISE);
        assertThat(report.summaryByStatus().get(1).status()).isEqualTo(ProjectStatus.ENCERRADO);
    }
}
