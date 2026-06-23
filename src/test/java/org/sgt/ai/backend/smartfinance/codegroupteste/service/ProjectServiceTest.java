package org.sgt.ai.backend.smartfinance.codegroupteste.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.sgt.ai.backend.smartfinance.codegroupteste.domain.Member;
import org.sgt.ai.backend.smartfinance.codegroupteste.domain.Project;
import org.sgt.ai.backend.smartfinance.codegroupteste.domain.enums.ProjectStatus;
import org.sgt.ai.backend.smartfinance.codegroupteste.dto.project.MemberAllocationRequest;
import org.sgt.ai.backend.smartfinance.codegroupteste.dto.project.ProjectRequest;
import org.sgt.ai.backend.smartfinance.codegroupteste.exception.BusinessRuleException;
import org.sgt.ai.backend.smartfinance.codegroupteste.exception.InvalidStatusTransitionException;
import org.sgt.ai.backend.smartfinance.codegroupteste.exception.ResourceNotFoundException;
import org.sgt.ai.backend.smartfinance.codegroupteste.port.MemberProvider;
import org.sgt.ai.backend.smartfinance.codegroupteste.repository.ProjectRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProjectServiceTest {

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private MemberProvider memberProvider;

    @InjectMocks
    private ProjectService projectService;

    private Member funcionario;
    private Member manager;

    @BeforeEach
    void setUp() {
        manager = member(1L, "Gerente", "funcionario");
        funcionario = member(2L, "Dev", "funcionario");
    }

    private Member member(Long id, String name, String attribution) {
        Member m = new Member(name, attribution);
        m.setId(id);
        return m;
    }

    private Project project(Long id, ProjectStatus status) {
        Project p = new Project();
        p.setId(id);
        p.setName("Projeto " + id);
        p.setStartDate(LocalDate.of(2026, 1, 1));
        p.setExpectedEndDate(LocalDate.of(2026, 3, 1));
        p.setTotalBudget(new BigDecimal("50000"));
        p.setManager(manager);
        p.setStatus(status);
        return p;
    }

    // ---------- create ----------

    @Test
    @DisplayName("create define status inicial EM_ANALISE e persiste")
    void createSetsInitialStatus() {
        ProjectRequest request = new ProjectRequest(
                "Novo", LocalDate.of(2026, 1, 1), LocalDate.of(2026, 2, 1),
                new BigDecimal("80000"), "desc", 1L);
        when(memberProvider.getById(1L)).thenReturn(manager);
        when(projectRepository.save(any(Project.class))).thenAnswer(inv -> inv.getArgument(0));

        Project created = projectService.create(request);

        assertThat(created.getStatus()).isEqualTo(ProjectStatus.EM_ANALISE);
        assertThat(created.getManager()).isEqualTo(manager);
        verify(projectRepository).save(any(Project.class));
    }

    @Test
    @DisplayName("create rejeita previsao de termino anterior ao inicio")
    void createRejectsInvalidDates() {
        ProjectRequest request = new ProjectRequest(
                "Invalido", LocalDate.of(2026, 5, 1), LocalDate.of(2026, 1, 1),
                new BigDecimal("80000"), "desc", 1L);

        assertThatThrownBy(() -> projectService.create(request))
                .isInstanceOf(BusinessRuleException.class);
        verify(projectRepository, never()).save(any());
    }

    // ---------- getById ----------

    @Test
    @DisplayName("getById lanca ResourceNotFound quando inexistente")
    void getByIdNotFound() {
        when(projectRepository.findById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> projectService.getById(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // ---------- delete ----------

    @Test
    @DisplayName("delete bloqueado para INICIADO, EM_ANDAMENTO e ENCERRADO")
    void deleteBlockedByStatus() {
        for (ProjectStatus blocking : List.of(
                ProjectStatus.INICIADO, ProjectStatus.EM_ANDAMENTO, ProjectStatus.ENCERRADO)) {
            when(projectRepository.findById(10L)).thenReturn(Optional.of(project(10L, blocking)));
            assertThatThrownBy(() -> projectService.delete(10L))
                    .isInstanceOf(BusinessRuleException.class);
        }
        verify(projectRepository, never()).delete(any());
    }

    @Test
    @DisplayName("delete permitido para status que nao bloqueiam")
    void deleteAllowed() {
        Project p = project(11L, ProjectStatus.EM_ANALISE);
        when(projectRepository.findById(11L)).thenReturn(Optional.of(p));

        projectService.delete(11L);

        verify(projectRepository).delete(p);
    }

    // ---------- changeStatus ----------

    @Test
    @DisplayName("changeStatus avanca uma etapa valida")
    void changeStatusValid() {
        Project p = project(20L, ProjectStatus.EM_ANALISE);
        when(projectRepository.findById(20L)).thenReturn(Optional.of(p));
        when(projectRepository.save(any(Project.class))).thenAnswer(inv -> inv.getArgument(0));

        Project updated = projectService.changeStatus(20L, ProjectStatus.ANALISE_REALIZADA);

        assertThat(updated.getStatus()).isEqualTo(ProjectStatus.ANALISE_REALIZADA);
    }

    @Test
    @DisplayName("changeStatus rejeita pulo de etapa")
    void changeStatusInvalid() {
        Project p = project(21L, ProjectStatus.EM_ANALISE);
        when(projectRepository.findById(21L)).thenReturn(Optional.of(p));

        assertThatThrownBy(() -> projectService.changeStatus(21L, ProjectStatus.INICIADO))
                .isInstanceOf(InvalidStatusTransitionException.class);
        verify(projectRepository, never()).save(any());
    }

    @Test
    @DisplayName("ao encerrar, registra a data real de termino")
    void changeStatusToEncerradoSetsActualEndDate() {
        Project p = project(22L, ProjectStatus.EM_ANDAMENTO);
        p.setActualEndDate(null);
        when(projectRepository.findById(22L)).thenReturn(Optional.of(p));
        when(projectRepository.save(any(Project.class))).thenAnswer(inv -> inv.getArgument(0));

        Project updated = projectService.changeStatus(22L, ProjectStatus.ENCERRADO);

        assertThat(updated.getStatus()).isEqualTo(ProjectStatus.ENCERRADO);
        assertThat(updated.getActualEndDate()).isNotNull();
    }

    // ---------- allocateMembers ----------

    @Test
    @DisplayName("allocate rejeita lista vazia (menos de 1 membro)")
    void allocateRejectsEmpty() {
        when(projectRepository.findById(30L)).thenReturn(Optional.of(project(30L, ProjectStatus.EM_ANALISE)));

        assertThatThrownBy(() -> projectService.allocateMembers(30L,
                new MemberAllocationRequest(List.of())))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    @DisplayName("allocate rejeita mais de 10 membros")
    void allocateRejectsMoreThanTen() {
        when(projectRepository.findById(31L)).thenReturn(Optional.of(project(31L, ProjectStatus.EM_ANALISE)));
        List<Long> ids = List.of(1L, 2L, 3L, 4L, 5L, 6L, 7L, 8L, 9L, 10L, 11L);

        assertThatThrownBy(() -> projectService.allocateMembers(31L,
                new MemberAllocationRequest(ids)))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    @DisplayName("allocate rejeita membro que nao e funcionario")
    void allocateRejectsNonFuncionario() {
        Project p = project(32L, ProjectStatus.EM_ANALISE);
        Member terceiro = member(5L, "Terceiro", "terceirizado");
        when(projectRepository.findById(32L)).thenReturn(Optional.of(p));
        when(memberProvider.getByIds(any())).thenReturn(List.of(terceiro));

        assertThatThrownBy(() -> projectService.allocateMembers(32L,
                new MemberAllocationRequest(List.of(5L))))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    @DisplayName("allocate rejeita membro com 3 alocacoes ativas")
    void allocateRejectsOverloadedMember() {
        Project p = project(33L, ProjectStatus.EM_ANALISE);
        when(projectRepository.findById(33L)).thenReturn(Optional.of(p));
        when(memberProvider.getByIds(any())).thenReturn(List.of(funcionario));
        when(projectRepository.countActiveAllocations(eq(2L), anyLong(), any())).thenReturn(3L);

        assertThatThrownBy(() -> projectService.allocateMembers(33L,
                new MemberAllocationRequest(List.of(2L))))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    @DisplayName("allocate aplica conjunto de membros validos")
    void allocateHappyPath() {
        Project p = project(34L, ProjectStatus.EM_ANALISE);
        Member outro = member(3L, "Dev2", "funcionario");
        when(projectRepository.findById(34L)).thenReturn(Optional.of(p));
        when(memberProvider.getByIds(any())).thenReturn(List.of(funcionario, outro));
        when(projectRepository.countActiveAllocations(anyLong(), anyLong(), any())).thenReturn(0L);
        when(projectRepository.save(any(Project.class))).thenAnswer(inv -> inv.getArgument(0));

        Project updated = projectService.allocateMembers(34L,
                new MemberAllocationRequest(List.of(2L, 3L)));

        assertThat(updated.getMembers()).containsExactlyInAnyOrder(funcionario, outro);
    }
}
