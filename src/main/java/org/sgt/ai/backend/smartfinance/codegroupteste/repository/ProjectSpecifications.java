package org.sgt.ai.backend.smartfinance.codegroupteste.repository;

import org.sgt.ai.backend.smartfinance.codegroupteste.domain.Project;
import org.sgt.ai.backend.smartfinance.codegroupteste.dto.project.ProjectFilter;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

/**
 * Construcao de filtros dinamicos para a listagem paginada de projetos.
 * Observacao: o risco e calculado dinamicamente e, por isso, nao e filtravel
 * diretamente em consulta JPQL/Criteria.
 */
public final class ProjectSpecifications {

    private ProjectSpecifications() {
    }

    public static Specification<Project> fromFilter(ProjectFilter filter) {
        return (root, query, cb) -> {
            List<jakarta.persistence.criteria.Predicate> predicates = new ArrayList<>();
            if (filter == null) {
                return cb.conjunction();
            }
            if (filter.name() != null && !filter.name().isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("name")),
                        "%" + filter.name().toLowerCase() + "%"));
            }
            if (filter.status() != null) {
                predicates.add(cb.equal(root.get("status"), filter.status()));
            }
            if (filter.managerId() != null) {
                predicates.add(cb.equal(root.get("manager").get("id"), filter.managerId()));
            }
            if (filter.minBudget() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("totalBudget"), filter.minBudget()));
            }
            if (filter.maxBudget() != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("totalBudget"), filter.maxBudget()));
            }
            return cb.and(predicates.toArray(jakarta.persistence.criteria.Predicate[]::new));
        };
    }
}
