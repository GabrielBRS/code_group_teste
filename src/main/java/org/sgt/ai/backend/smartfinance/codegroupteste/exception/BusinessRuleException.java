package org.sgt.ai.backend.smartfinance.codegroupteste.exception;

/** Violacao de regra de negocio. Mapeada para HTTP 422 (Unprocessable Entity). */
public class BusinessRuleException extends RuntimeException {

    public BusinessRuleException(String message) {
        super(message);
    }
}
