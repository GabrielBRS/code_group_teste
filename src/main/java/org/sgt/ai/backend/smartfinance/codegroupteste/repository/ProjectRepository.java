package org.sgt.ai.backend.smartfinance.codegroupteste.repository;

import org.sgt.ai.backend.smartfinance.codegroupteste.domain.Project;
import org.sgt.ai.backend.smartfinance.codegroupteste.domain.enums.ProjectStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ProjectRepository extends JpaRepository<Project, Long>,
        JpaSpecificationExecutor<Project> {

    @EntityGraph(attributePaths = {"members", "manager"})
    Optional<Project> findWithMembersById(Long id);

    /**
     * Conta as alocacoes "ativas" de um membro (projetos com status diferente
     * dos informados), excluindo um projeto especifico (para suportar a
     * semantica de substituicao ao realocar no proprio projeto).
     */
    @Query("""
            select count(p) from Project p
            join p.members m
            where m.id = :memberId
              and (:projectId is null or p.id <> :projectId)
              and p.status not in :excludedStatuses
            """)
    long countActiveAllocations(@Param("memberId") Long memberId,
                                @Param("projectId") Long projectId,
                                @Param("excludedStatuses") Collection<ProjectStatus> excludedStatuses);

    /** Agregacao por status: [status, quantidade, soma do orcamento]. */
    @Query("""
            select p.status, count(p), coalesce(sum(p.totalBudget), 0)
            from Project p
            group by p.status
            """)
    List<Object[]> aggregateByStatus();

    /** Projetos encerrados com data real de termino preenchida (para media). */
    @Query("""
            select p from Project p
            where p.status = org.sgt.ai.backend.smartfinance.codegroupteste.domain.enums.ProjectStatus.ENCERRADO
              and p.actualEndDate is not null
            """)
    List<Project> findClosedWithActualEnd();

    /** Total de membros unicos alocados em qualquer projeto. */
    @Query("select count(distinct m.id) from Project p join p.members m")
    long countDistinctAllocatedMembers();
}
