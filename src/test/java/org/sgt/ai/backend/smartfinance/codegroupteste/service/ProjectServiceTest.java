package org.sgt.ai.backend.smartfinance.codegroupteste.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.sgt.ai.backend.smartfinance.codegroupteste.domain.Member;
import org.sgt.ai.backend.smartfinance.codegroupteste.domain.Project;
import org.sgt.ai.backend.smartfinance.codegroupteste.domain.enums.ProjectStatus;
import org.sgt.ai.backend.smartfinance.codegroupteste.dto.project.MemberAllocationRequest;
import org.sgt.ai.backend.smartfinance.codegroupteste.dto.project.ProjectFilter;
import org.sgt.ai.backend.smartfinance.codegroupteste.dto.project.ProjectRequest;
import org.sgt.ai.backend.smartfinance.codegroupteste.dto.project.ProjectUpdateRequest;
import org.sgt.ai.backend.smartfinance.codegroupteste.exception.BusinessRuleException;
import org.sgt.ai.backend.smartfinance.codegroupteste.exception.InvalidStatusTransitionException;
import org.sgt.ai.backend.smartfinance.codegroupteste.exception.ResourceNotFoundException;
import org.sgt.ai.backend.smartfinance.codegroupteste.port.MemberProvider;
import org.sgt.ai.backend.smartfinance.codegroupteste.repository.ProjectRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

/**
 * Testes unitarios de {@link ProjectService}.
 *
 * Estrategia: Mockito puro. {@link ProjectRepository} e {@link MemberProvider}
 * sao mockados; {@link ProjectStatus} (enum) NAO e mockavel e roda de verdade,
 * o que e desejado -- e nele que vivem blocksDeletion()/canTransitionTo(), a
 * logica que de fato queremos exercitar. {@code ProjectSpecifications.fromFilter}
 * e static e puro, entao deixamos executar e casamos o argumento por tipo.
 *
 * Cobre todos os ramos: validacao de datas, orElseThrow dos finders, regra de
 * exclusao, os tres caminhos de changeStatus e os cinco de allocateMembers.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("ProjectService :: testes unitarios (Mockito puro)")
class ProjectServiceTest {

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private MemberProvider memberProvider;

    @InjectMocks
    private ProjectService service;

    // ----------------------------------------------------------------- create

    @Nested
    @DisplayName("create")
    class Create {

        @Test
        @DisplayName("com datas validas monta o projeto, aplica status inicial e salva")
        void deveCriarComStatusInicial() {
            ProjectRequest request = mock(ProjectRequest.class);
            Member manager = mock(Member.class);
            Project saved = mock(Project.class);

            LocalDate start = LocalDate.of(2026, 2, 1);
            LocalDate end = LocalDate.of(2026, 12, 31);
            BigDecimal budget = new BigDecimal("100000.00");

            given(request.startDate()).willReturn(start);
            given(request.expectedEndDate()).willReturn(end);
            given(request.name()).willReturn("Apollo");
            given(request.totalBudget()).willReturn(budget);
            given(request.description()).willReturn("descricao");
            given(request.managerId()).willReturn(9L);
            given(memberProvider.getById(9L)).willReturn(manager);
            given(projectRepository.save(any(Project.class))).willReturn(saved);

            Project result = service.create(request);

            assertThat(result).isSameAs(saved);

            ArgumentCaptor<Project> captor = ArgumentCaptor.forClass(Project.class);
            verify(projectRepository).save(captor.capture());
            Project montado = captor.getValue();
            assertThat(montado.getName()).isEqualTo("Apollo");
            assertThat(montado.getStartDate()).isEqualTo(start);
            assertThat(montado.getExpectedEndDate()).isEqualTo(end);
            assertThat(montado.getTotalBudget()).isEqualByComparingTo(budget);
            assertThat(montado.getDescription()).isEqualTo("descricao");
            assertThat(montado.getManager()).isSameAs(manager);
            assertThat(montado.getStatus()).isEqualTo(ProjectStatus.initial());

            verify(memberProvider).getById(9L);
        }

        @Test
        @DisplayName("com termino anterior ao inicio lanca BusinessRuleException e nao toca repositorio")
        void deveRejeitarDatasInvalidas() {
            ProjectRequest request = mock(ProjectRequest.class);
            given(request.startDate()).willReturn(LocalDate.of(2026, 3, 10));
            given(request.expectedEndDate()).willReturn(LocalDate.of(2026, 3, 1));

            assertThatThrownBy(() -> service.create(request))
                    .isInstanceOf(BusinessRuleException.class);

            verifyNoInteractions(memberProvider, projectRepository);
        }
    }

    // ---------------------------------------------------------------- getById

    @Nested
    @DisplayName("getById")
    class GetById {

        @Test
        @DisplayName("quando existe retorna o projeto")
        void deveRetornarQuandoExiste() {
            Project project = mock(Project.class);
            given(projectRepository.findById(1L)).willReturn(Optional.of(project));

            assertThat(service.getById(1L)).isSameAs(project);
        }

        @Test
        @DisplayName("quando nao existe lanca ResourceNotFoundException")
        void deveLancarQuandoNaoExiste() {
            given(projectRepository.findById(99L)).willReturn(Optional.empty());

            assertThatThrownBy(() -> service.getById(99L))
                    .isInstanceOf(ResourceNotFoundException.class);
        }
    }

    // ------------------------------------------------------------------- list

    @Nested
    @DisplayName("list")
    class ListProjects {

        @Test
        @DisplayName("delega ao repositorio com a Specification do filtro e o Pageable")
        @SuppressWarnings("unchecked")
        void deveDelegarComSpecificationEPageable() {
            ProjectFilter filter = new ProjectFilter(null, null, null, null, null);
            Pageable pageable = PageRequest.of(0, 20);
            Page<Project> page = new PageImpl<>(List.of(mock(Project.class)));

            given(projectRepository.findAll(any(Specification.class), eq(pageable))).willReturn(page);

            Page<Project> result = service.list(filter, pageable);

            assertThat(result).isSameAs(page);
            verify(projectRepository).findAll(any(Specification.class), eq(pageable));
        }
    }

    // ----------------------------------------------------------------- update

    @Nested
    @DisplayName("update")
    class Update {

        @Test
        @DisplayName("com dados validos atualiza os campos e salva")
        void deveAtualizar() {
            ProjectUpdateRequest request = mock(ProjectUpdateRequest.class);
            Project project = mock(Project.class);
            Member manager = mock(Member.class);
            Project saved = mock(Project.class);

            given(request.startDate()).willReturn(LocalDate.of(2026, 1, 1));
            given(request.expectedEndDate()).willReturn(LocalDate.of(2026, 6, 1));
            given(request.name()).willReturn("Gemini");
            given(request.totalBudget()).willReturn(new BigDecimal("50000"));
            given(request.description()).willReturn("nova descricao");
            given(request.managerId()).willReturn(4L);
            given(projectRepository.findWithMembersById(7L)).willReturn(Optional.of(project));
            given(memberProvider.getById(4L)).willReturn(manager);
            given(projectRepository.save(project)).willReturn(saved);

            Project result = service.update(7L, request);

            assertThat(result).isSameAs(saved);
            verify(project).setName("Gemini");
            verify(project).setManager(manager);
            verify(projectRepository).save(project);
        }

        @Test
        @DisplayName("com datas invalidas lanca BusinessRuleException antes de buscar o projeto")
        void deveRejeitarDatasInvalidas() {
            ProjectUpdateRequest request = mock(ProjectUpdateRequest.class);
            given(request.startDate()).willReturn(LocalDate.of(2026, 5, 10));
            given(request.expectedEndDate()).willReturn(LocalDate.of(2026, 5, 1));

            assertThatThrownBy(() -> service.update(7L, request))
                    .isInstanceOf(BusinessRuleException.class);

            verifyNoInteractions(projectRepository, memberProvider);
        }

        @Test
        @DisplayName("quando o projeto nao existe lanca ResourceNotFoundException")
        void deveLancarQuandoNaoEncontrado() {
            ProjectUpdateRequest request = mock(ProjectUpdateRequest.class);
            given(request.startDate()).willReturn(LocalDate.of(2026, 1, 1));
            given(request.expectedEndDate()).willReturn(LocalDate.of(2026, 6, 1));
            given(projectRepository.findWithMembersById(7L)).willReturn(Optional.empty());

            assertThatThrownBy(() -> service.update(7L, request))
                    .isInstanceOf(ResourceNotFoundException.class);

            verifyNoInteractions(memberProvider);
            verify(projectRepository, never()).save(any(Project.class));
        }
    }

    // ----------------------------------------------------------------- delete

    @Nested
    @DisplayName("delete")
    class Delete {

        @ParameterizedTest(name = "status {0} bloqueia a exclusao")
        @EnumSource(value = ProjectStatus.class, names = {"INICIADO", "EM_ANDAMENTO", "ENCERRADO"})
        @DisplayName("bloqueia exclusao para status iniciado/em-andamento/encerrado")
        void deveBloquearExclusao(ProjectStatus status) {
            Project project = mock(Project.class);
            given(projectRepository.findById(1L)).willReturn(Optional.of(project));
            given(project.getStatus()).willReturn(status);

            assertThatThrownBy(() -> service.delete(1L))
                    .isInstanceOf(BusinessRuleException.class);

            verify(projectRepository, never()).delete(any(Project.class));
        }

        @Test
        @DisplayName("permite exclusao para status que nao bloqueia (ex.: EM_ANALISE)")
        void devePermitirExclusao() {
            Project project = mock(Project.class);
            given(projectRepository.findById(1L)).willReturn(Optional.of(project));
            given(project.getStatus()).willReturn(ProjectStatus.EM_ANALISE);

            service.delete(1L);

            verify(projectRepository).delete(project);
        }
    }

    // ------------------------------------------------------------- changeStatus

    @Nested
    @DisplayName("changeStatus")
    class ChangeStatus {

        @Test
        @DisplayName("ao encerrar sem data de termino registra a data atual")
        void deveRegistrarDataAoEncerrar() {
            Project project = mock(Project.class);
            given(projectRepository.findWithMembersById(1L)).willReturn(Optional.of(project));
            given(project.getStatus()).willReturn(ProjectStatus.EM_ANDAMENTO);
            given(project.getActualEndDate()).willReturn(null);
            given(projectRepository.save(project)).willReturn(project);

            service.changeStatus(1L, ProjectStatus.ENCERRADO);

            verify(project).setStatus(ProjectStatus.ENCERRADO);
            verify(project).setActualEndDate(any(LocalDate.class));
        }

        @Test
        @DisplayName("ao encerrar com data ja preenchida nao sobrescreve")
        void naoDeveSobrescreverDataExistente() {
            Project project = mock(Project.class);
            given(projectRepository.findWithMembersById(1L)).willReturn(Optional.of(project));
            given(project.getStatus()).willReturn(ProjectStatus.EM_ANDAMENTO);
            given(project.getActualEndDate()).willReturn(LocalDate.of(2026, 3, 1));
            given(projectRepository.save(project)).willReturn(project);

            service.changeStatus(1L, ProjectStatus.ENCERRADO);

            verify(project).setStatus(ProjectStatus.ENCERRADO);
            verify(project, never()).setActualEndDate(any());
        }

        @Test
        @DisplayName("transicao invalida lanca InvalidStatusTransitionException e nao salva")
        void deveRejeitarTransicaoInvalida() {
            Project project = mock(Project.class);
            given(projectRepository.findWithMembersById(1L)).willReturn(Optional.of(project));
            given(project.getStatus()).willReturn(ProjectStatus.EM_ANALISE);

            // pular de EM_ANALISE direto para ENCERRADO nao e permitido
            assertThatThrownBy(() -> service.changeStatus(1L, ProjectStatus.ENCERRADO))
                    .isInstanceOf(InvalidStatusTransitionException.class);

            verify(project, never()).setStatus(any());
            verify(projectRepository, never()).save(any(Project.class));
        }

        @Test
        @DisplayName("quando o projeto nao existe lanca ResourceNotFoundException")
        void deveLancarQuandoNaoEncontrado() {
            given(projectRepository.findWithMembersById(1L)).willReturn(Optional.empty());

            assertThatThrownBy(() -> service.changeStatus(1L, ProjectStatus.INICIADO))
                    .isInstanceOf(ResourceNotFoundException.class);
        }
    }

    // -------------------------------------------------------------- allocate

    @Nested
    @DisplayName("allocateMembers")
    class AllocateMembers {

        @Test
        @DisplayName("com membros validos substitui o conjunto e salva")
        @SuppressWarnings("unchecked")
        void deveAlocar() {
            MemberAllocationRequest request = mock(MemberAllocationRequest.class);
            Project project = mock(Project.class);
            Member m1 = mock(Member.class);
            Member m2 = mock(Member.class);
            Project saved = mock(Project.class);

            given(projectRepository.findById(5L)).willReturn(Optional.of(project));
            given(project.getId()).willReturn(5L);
            given(request.memberIds()).willReturn(List.of(1L, 2L));
            given(memberProvider.getByIds(List.of(1L, 2L))).willReturn(List.of(m1, m2));
            given(m1.isFuncionario()).willReturn(true);
            given(m2.isFuncionario()).willReturn(true);
            given(m1.getId()).willReturn(1L);
            given(m2.getId()).willReturn(2L);
            given(projectRepository.countActiveAllocations(1L, 5L, ProjectService.INACTIVE_STATUSES))
                    .willReturn(0L);
            given(projectRepository.countActiveAllocations(2L, 5L, ProjectService.INACTIVE_STATUSES))
                    .willReturn(1L);
            given(projectRepository.save(project)).willReturn(saved);

            Project result = service.allocateMembers(5L, request);

            assertThat(result).isSameAs(saved);
            ArgumentCaptor<Set<Member>> captor = ArgumentCaptor.forClass(Set.class);
            verify(project).setMembers(captor.capture());
            assertThat(captor.getValue()).containsExactly(m1, m2);
        }

        @Test
        @DisplayName("deduplica ids antes de buscar os membros")
        void deveDeduplicarIds() {
            MemberAllocationRequest request = mock(MemberAllocationRequest.class);
            Project project = mock(Project.class);
            Member m1 = mock(Member.class);
            Member m2 = mock(Member.class);

            given(projectRepository.findById(5L)).willReturn(Optional.of(project));
            given(project.getId()).willReturn(5L);
            given(request.memberIds()).willReturn(List.of(1L, 1L, 2L));
            given(memberProvider.getByIds(List.of(1L, 2L))).willReturn(List.of(m1, m2));
            given(m1.isFuncionario()).willReturn(true);
            given(m2.isFuncionario()).willReturn(true);
            given(m1.getId()).willReturn(1L);
            given(m2.getId()).willReturn(2L);
            given(projectRepository.countActiveAllocations(any(), any(), any())).willReturn(0L);
            given(projectRepository.save(project)).willReturn(project);

            service.allocateMembers(5L, request);

            verify(memberProvider).getByIds(List.of(1L, 2L));
        }

        @Test
        @DisplayName("com lista vazia lanca BusinessRuleException")
        void deveRejeitarListaVazia() {
            MemberAllocationRequest request = mock(MemberAllocationRequest.class);
            Project project = mock(Project.class);
            given(projectRepository.findById(5L)).willReturn(Optional.of(project));
            given(request.memberIds()).willReturn(List.of());

            assertThatThrownBy(() -> service.allocateMembers(5L, request))
                    .isInstanceOf(BusinessRuleException.class);

            verify(memberProvider, never()).getByIds(any());
        }

        @Test
        @DisplayName("com mais de 10 membros lanca BusinessRuleException")
        void deveRejeitarAcimaDoMaximo() {
            MemberAllocationRequest request = mock(MemberAllocationRequest.class);
            Project project = mock(Project.class);
            given(projectRepository.findById(5L)).willReturn(Optional.of(project));
            given(request.memberIds())
                    .willReturn(List.of(1L, 2L, 3L, 4L, 5L, 6L, 7L, 8L, 9L, 10L, 11L));

            assertThatThrownBy(() -> service.allocateMembers(5L, request))
                    .isInstanceOf(BusinessRuleException.class);

            verify(memberProvider, never()).getByIds(any());
        }

        @Test
        @DisplayName("com membro nao-funcionario lanca BusinessRuleException")
        void deveRejeitarNaoFuncionario() {
            MemberAllocationRequest request = mock(MemberAllocationRequest.class);
            Project project = mock(Project.class);
            Member m1 = mock(Member.class);

            given(projectRepository.findById(5L)).willReturn(Optional.of(project));
            given(request.memberIds()).willReturn(List.of(1L));
            given(memberProvider.getByIds(List.of(1L))).willReturn(List.of(m1));
            given(m1.isFuncionario()).willReturn(false);
            given(m1.getId()).willReturn(1L);
            given(m1.getName()).willReturn("Fulano");

            assertThatThrownBy(() -> service.allocateMembers(5L, request))
                    .isInstanceOf(BusinessRuleException.class);

            verify(projectRepository, never()).save(any(Project.class));
        }

        @Test
        @DisplayName("com membro acima do teto de alocacoes ativas lanca BusinessRuleException")
        void deveRejeitarExcessoDeAlocacoes() {
            MemberAllocationRequest request = mock(MemberAllocationRequest.class);
            Project project = mock(Project.class);
            Member m1 = mock(Member.class);

            given(projectRepository.findById(5L)).willReturn(Optional.of(project));
            given(project.getId()).willReturn(5L);
            given(request.memberIds()).willReturn(List.of(1L));
            given(memberProvider.getByIds(List.of(1L))).willReturn(List.of(m1));
            given(m1.isFuncionario()).willReturn(true);
            given(m1.getId()).willReturn(1L);
            given(projectRepository.countActiveAllocations(1L, 5L, ProjectService.INACTIVE_STATUSES))
                    .willReturn(3L);

            assertThatThrownBy(() -> service.allocateMembers(5L, request))
                    .isInstanceOf(BusinessRuleException.class);

            verify(projectRepository, never()).save(any(Project.class));
        }
    }

}