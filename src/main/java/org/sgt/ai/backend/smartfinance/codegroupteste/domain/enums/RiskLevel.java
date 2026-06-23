package org.sgt.ai.backend.smartfinance.codegroupteste.domain.enums;

/**
 * Classificacao de risco do projeto. Calculada dinamicamente (nao persistida)
 * a partir do orcamento e da duracao prevista.
 */
public enum RiskLevel {
    BAIXO,
    MEDIO,
    ALTO
}
