package org.sgt.ai.backend.smartfinance.codegroupteste.dto.project;

import jakarta.validation.constraints.NotNull;

import org.sgt.ai.backend.smartfinance.codegroupteste.domain.enums.ProjectStatus;

/** Payload de transicao de status. */
public record ProjectStatusUpdateRequest(

        @NotNull(message = "O novo status e obrigatorio.")
        ProjectStatus status
) {
}
