package org.sgt.ai.backend.smartfinance.codegroupteste.exception;

import org.sgt.ai.backend.smartfinance.codegroupteste.domain.enums.ProjectStatus;

/** Transicao de status invalida (pulo de etapa ou estado terminal). */
public class InvalidStatusTransitionException extends BusinessRuleException {

    public InvalidStatusTransitionException(ProjectStatus from, ProjectStatus to) {
        super("Transicao de status invalida: de " + from + " para " + to
                + ". A sequencia logica nao pode ser violada.");
    }
}
