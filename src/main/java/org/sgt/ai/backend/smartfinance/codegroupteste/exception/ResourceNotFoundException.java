package org.sgt.ai.backend.smartfinance.codegroupteste.exception;

/** Lancada quando uma entidade nao e encontrada. Mapeada para HTTP 404. */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }

    public static ResourceNotFoundException of(String resource, Object id) {
        return new ResourceNotFoundException(resource + " nao encontrado(a) para o id: " + id);
    }
}
