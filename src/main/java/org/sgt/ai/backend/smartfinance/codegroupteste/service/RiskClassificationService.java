package org.sgt.ai.backend.smartfinance.codegroupteste.service;

import org.sgt.ai.backend.smartfinance.codegroupteste.domain.Project;
import org.sgt.ai.backend.smartfinance.codegroupteste.domain.enums.RiskLevel;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * Classificacao de risco calculada dinamicamente.
 *
 * Regras (resolvidas do maior risco para o menor, pois as faixas se sobrepoem):
 * <ul>
 *   <li>ALTO  : orcamento &gt; R$ 500.000 OU prazo &gt; 6 meses;</li>
 *   <li>MEDIO : orcamento entre R$ 100.001 e R$ 500.000 OU prazo entre 3 e 6 meses;</li>
 *   <li>BAIXO : orcamento ate R$ 100.000 E prazo &le; 3 meses.</li>
 * </ul>
 *
 * Convencao de prazo: numero inteiro de meses completos entre a data de inicio
 * e a previsao de termino (ChronoUnit.MONTHS).
 */
@Service
public class RiskClassificationService {

    static final BigDecimal LOW_BUDGET_LIMIT = new BigDecimal("100000");
    static final BigDecimal HIGH_BUDGET_LIMIT = new BigDecimal("500000");
    static final long LOW_MONTHS_LIMIT = 3L;
    static final long HIGH_MONTHS_LIMIT = 6L;

    public RiskLevel classify(Project project) {
        return classify(project.getTotalBudget(), project.getStartDate(),
                project.getExpectedEndDate());
    }

    public RiskLevel classify(BigDecimal budget, LocalDate startDate, LocalDate expectedEndDate) {
        long months = durationInMonths(startDate, expectedEndDate);

        boolean highRisk = budget.compareTo(HIGH_BUDGET_LIMIT) > 0 || months > HIGH_MONTHS_LIMIT;
        if (highRisk) {
            return RiskLevel.ALTO;
        }

        boolean mediumByBudget = budget.compareTo(LOW_BUDGET_LIMIT) > 0
                && budget.compareTo(HIGH_BUDGET_LIMIT) <= 0;
        boolean mediumByDuration = months > LOW_MONTHS_LIMIT && months <= HIGH_MONTHS_LIMIT;
        if (mediumByBudget || mediumByDuration) {
            return RiskLevel.MEDIO;
        }

        return RiskLevel.BAIXO;
    }

    long durationInMonths(LocalDate start, LocalDate end) {
        if (start == null || end == null) {
            return 0L;
        }
        return ChronoUnit.MONTHS.between(start, end);
    }
}
