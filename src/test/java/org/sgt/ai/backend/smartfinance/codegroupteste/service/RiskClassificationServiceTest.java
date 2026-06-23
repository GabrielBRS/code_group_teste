package org.sgt.ai.backend.smartfinance.codegroupteste.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.sgt.ai.backend.smartfinance.codegroupteste.domain.enums.RiskLevel;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class RiskClassificationServiceTest {

    private final RiskClassificationService service = new RiskClassificationService();

    private static final LocalDate START = LocalDate.of(2026, 1, 1);

    private RiskLevel classify(String budget, LocalDate end) {
        return service.classify(new BigDecimal(budget), START, end);
    }

    @Test
    @DisplayName("BAIXO: orcamento ate 100.000 E prazo <= 3 meses")
    void lowRisk() {
        assertThat(classify("100000", START.plusMonths(3))).isEqualTo(RiskLevel.BAIXO);
        assertThat(classify("50000", START.plusMonths(1))).isEqualTo(RiskLevel.BAIXO);
        assertThat(classify("0.01", START)).isEqualTo(RiskLevel.BAIXO);
    }

    @Test
    @DisplayName("MEDIO por orcamento: entre 100.001 e 500.000 com prazo curto")
    void mediumByBudget() {
        assertThat(classify("100001", START.plusMonths(1))).isEqualTo(RiskLevel.MEDIO);
        assertThat(classify("300000", START.plusMonths(2))).isEqualTo(RiskLevel.MEDIO);
        assertThat(classify("500000", START.plusMonths(3))).isEqualTo(RiskLevel.MEDIO);
    }

    @Test
    @DisplayName("MEDIO por prazo: entre 3 e 6 meses com orcamento baixo")
    void mediumByDuration() {
        assertThat(classify("100000", START.plusMonths(4))).isEqualTo(RiskLevel.MEDIO);
        assertThat(classify("100000", START.plusMonths(6))).isEqualTo(RiskLevel.MEDIO);
    }

    @Test
    @DisplayName("ALTO por orcamento: acima de 500.000")
    void highByBudget() {
        assertThat(classify("500000.01", START.plusMonths(1))).isEqualTo(RiskLevel.ALTO);
        assertThat(classify("1000000", START.plusMonths(2))).isEqualTo(RiskLevel.ALTO);
    }

    @Test
    @DisplayName("ALTO por prazo: superior a 6 meses")
    void highByDuration() {
        assertThat(classify("10000", START.plusMonths(7))).isEqualTo(RiskLevel.ALTO);
        assertThat(classify("100000", START.plusMonths(12))).isEqualTo(RiskLevel.ALTO);
    }

    @Test
    @DisplayName("ALTO prevalece quando orcamento alto e prazo longo coincidem")
    void highRiskWinsWhenBothExtreme() {
        assertThat(classify("2000000", START.plusMonths(24))).isEqualTo(RiskLevel.ALTO);
    }

    @Test
    @DisplayName("orcamento alto prevalece sobre prazo curto")
    void budgetDominatesShortDuration() {
        assertThat(classify("600000", START.plusMonths(1))).isEqualTo(RiskLevel.ALTO);
    }

    @Test
    @DisplayName("prazo longo prevalece sobre orcamento baixo")
    void durationDominatesLowBudget() {
        assertThat(classify("1000", START.plusMonths(9))).isEqualTo(RiskLevel.ALTO);
    }

    @Test
    @DisplayName("duracao com datas nulas e tratada como zero meses")
    void nullDatesMeanZeroMonths() {
        assertThat(service.durationInMonths(null, null)).isZero();
        assertThat(service.durationInMonths(START, null)).isZero();
    }
}
