package org.sgt.ai.backend.smartfinance.codegroupteste.repository;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.test.context.ActiveProfiles;

import org.sgt.ai.backend.smartfinance.codegroupteste.domain.Member;
import org.sgt.ai.backend.smartfinance.codegroupteste.domain.Project;
import org.sgt.ai.backend.smartfinance.codegroupteste.domain.enums.ProjectStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Slice de {@link ProjectRepository}.
 *
 * Diferente do MemberRepository (interface vazia), aqui ha JPQL proprio
 * (@Query) que SO se valida executando contra um banco real -- mockar seria
 * tautologico e nao exercitaria a query. Estes testes verificam os joins, os
 * filtros de status, o null-handling, o group by/coalesce e o count distinct.
 *
 * Banco: H2 em MODE=PostgreSQL via perfil "test" (application-test.yml), com o
 * Flyway aplicando o V1__init_schema.sql. Todo o JPQL aqui e portavel (nao ha
 * SQL nativo), entao roda em H2 sem problema. @AutoConfigureTestDatabase(NONE)
 * preserva o datasource configurado no perfil.
 *
 * Pacotes de teste no padrao Spring Boot 4 (modularizado):
 *   - @DataJpaTest               -> org.springframework.boot.data.jpa.test.autoconfigure
 *   - TestEntityManager          -> org.springframework.boot.jpa.test.autoconfigure
 *   - @AutoConfigureTestDatabase -> org.springframework.boot.jdbc.test.autoconfigure
 */
@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@DisplayName("ProjectRepository :: slice @DataJpaTest (queries JPQL em H2/Postgres)")
class ProjectRepositoryTest {

    @Autowired
    private ProjectRepository repository;

    @Autowired
    private TestEntityManager em;

    private static final BigDecimal BUDGET = new BigDecimal("1000.00");

    // ----------------------------------------------------- findWithMembersById

    @Test
    @DisplayName("findWithMembersById carrega o projeto com os membros (EntityGraph)")
    void findWithMembersById_deveCarregarMembros() {
        Member mgr = persistMembro("Manager", true);
        Member m1 = persistMembro("Ana", true);
        Member m2 = persistMembro("Bia", true);
        Project p = persistProjeto(ProjectStatus.EM_ANDAMENTO, BUDGET, null, mgr, m1, m2);
        em.flush();
        em.clear();

        Optional<Project> found = repository.findWithMembersById(p.getId());

        assertThat(found).isPresent();
        assertThat(found.get().getMembers()).hasSize(2);
    }

    // --------------------------------------------------- countActiveAllocations

    @Test
    @DisplayName("countActiveAllocations conta projetos ativos, ignora status excluidos e o projeto informado")
    void countActiveAllocations_deveContarAtivos() {
        Member mgr = persistMembro("Manager", true);
        Member alvo = persistMembro("Alvo", true);

        Project ativo1 = persistProjeto(ProjectStatus.EM_ANDAMENTO, BUDGET, null, mgr, alvo);
        persistProjeto(ProjectStatus.ENCERRADO, BUDGET, LocalDate.now(), mgr, alvo); // excluido
        persistProjeto(ProjectStatus.INICIADO, BUDGET, null, mgr, alvo);              // ativo
        em.flush();

        Set<ProjectStatus> excluidos = Set.of(ProjectStatus.ENCERRADO, ProjectStatus.CANCELADO);

        // projectId null -> nao exclui nenhum: conta os 2 ativos (EM_ANDAMENTO + INICIADO)
        assertThat(repository.countActiveAllocations(alvo.getId(), null, excluidos))
                .isEqualTo(2L);

        // excluindo o projeto 'ativo1' -> sobra 1 (INICIADO)
        assertThat(repository.countActiveAllocations(alvo.getId(), ativo1.getId(), excluidos))
                .isEqualTo(1L);
    }

    // ------------------------------------------------------- aggregateByStatus

    @Test
    @DisplayName("aggregateByStatus agrupa por status com contagem e soma de orcamento")
    void aggregateByStatus_deveAgregar() {
        Member mgr = persistMembro("Manager", true);
        persistProjeto(ProjectStatus.EM_ANALISE, new BigDecimal("100"), null, mgr);
        persistProjeto(ProjectStatus.EM_ANALISE, new BigDecimal("200"), null, mgr);
        persistProjeto(ProjectStatus.INICIADO, new BigDecimal("50"), null, mgr);
        em.flush();

        List<Object[]> rows = repository.aggregateByStatus();

        Map<ProjectStatus, Long> counts = rows.stream()
                .collect(Collectors.toMap(r -> (ProjectStatus) r[0], r -> (Long) r[1]));
        Map<ProjectStatus, BigDecimal> sums = rows.stream()
                .collect(Collectors.toMap(r -> (ProjectStatus) r[0],
                        r -> new BigDecimal(r[2].toString())));

        assertThat(counts).containsEntry(ProjectStatus.EM_ANALISE, 2L)
                .containsEntry(ProjectStatus.INICIADO, 1L);
        assertThat(sums.get(ProjectStatus.EM_ANALISE)).isEqualByComparingTo("300");
        assertThat(sums.get(ProjectStatus.INICIADO)).isEqualByComparingTo("50");
    }

    // --------------------------------------------------- findClosedWithActualEnd

    @Test
    @DisplayName("findClosedWithActualEnd traz apenas encerrados com data real de termino")
    void findClosedWithActualEnd_deveFiltrar() {
        Member mgr = persistMembro("Manager", true);
        Project comData = persistProjeto(ProjectStatus.ENCERRADO, BUDGET, LocalDate.of(2026, 1, 15), mgr);
        persistProjeto(ProjectStatus.ENCERRADO, BUDGET, null, mgr);              // encerrado sem data
        persistProjeto(ProjectStatus.EM_ANDAMENTO, BUDGET, null, mgr);           // nao encerrado
        em.flush();

        List<Project> result = repository.findClosedWithActualEnd();

        assertThat(result).extracting(Project::getId).containsExactly(comData.getId());
    }

    // --------------------------------------------- countDistinctAllocatedMembers

    @Test
    @DisplayName("countDistinctAllocatedMembers conta membros unicos alocados (manager nao conta)")
    void countDistinctAllocatedMembers_deveContarDistintos() {
        Member mgr = persistMembro("Manager", true);
        Member m1 = persistMembro("Ana", true);
        Member m2 = persistMembro("Bia", true);

        persistProjeto(ProjectStatus.INICIADO, BUDGET, null, mgr, m1, m2);
        persistProjeto(ProjectStatus.EM_ANDAMENTO, BUDGET, null, mgr, m1); // m1 repetido
        em.flush();

        // m1 e m2 sao distintos; m1 aparece 2x mas conta 1; o manager nao e "member"
        assertThat(repository.countDistinctAllocatedMembers()).isEqualTo(2L);
    }

    // ------------------------------------------------------------- helpers

    /**
     * AJUSTE conforme a entidade Member real. O parametro 'funcionario' deve
     * resultar na atribuicao que faz Member.isFuncionario() retornar o valor
     * esperado. Exemplos:
     *   new Member(nome, funcionario ? Atribuicao.FUNCIONARIO : Atribuicao.TERCEIRO);
     *   Member m = new Member(); m.setNome(nome); m.setAtribuicao(...);
     */
    private Member persistMembro(String nome, boolean funcionario) {
        Member m = new Member(nome, funcionario ? "FUNCIONARIO" : "TERCEIRO");
        return em.persistAndFlush(m);
    }

    /**
     * Os setters usados aqui (setName/setStartDate/setExpectedEndDate/setStatus/
     * setTotalBudget/setActualEndDate/setManager/setMembers) sao os mesmos que o
     * ProjectService ja invoca, entao devem existir tal e qual. Ajuste apenas se
     * algum campo for obrigatorio (NOT NULL) e nao estiver sendo preenchido.
     */
    private Project persistProjeto(ProjectStatus status, BigDecimal budget,
                                   LocalDate actualEnd, Member manager, Member... members) {
        Project p = new Project();
        p.setName("Projeto-" + status);
        p.setStartDate(LocalDate.of(2026, 1, 1));
        p.setExpectedEndDate(LocalDate.of(2026, 12, 31));
        p.setStatus(status);
        p.setTotalBudget(budget);
        p.setActualEndDate(actualEnd);
        p.setManager(manager);
        p.setMembers(new HashSet<>(Arrays.asList(members)));
        return em.persistAndFlush(p);
    }
}