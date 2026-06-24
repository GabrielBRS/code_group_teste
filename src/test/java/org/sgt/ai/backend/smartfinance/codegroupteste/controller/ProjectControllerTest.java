package org.sgt.ai.backend.smartfinance.codegroupteste.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

// AJUSTE: troque .domain por .entity/.model se for o caso no seu projeto.
import org.sgt.ai.backend.smartfinance.codegroupteste.domain.Project;
import org.sgt.ai.backend.smartfinance.codegroupteste.domain.enums.ProjectStatus;
import org.sgt.ai.backend.smartfinance.codegroupteste.dto.project.MemberAllocationRequest;
import org.sgt.ai.backend.smartfinance.codegroupteste.dto.project.ProjectFilter;
import org.sgt.ai.backend.smartfinance.codegroupteste.dto.project.ProjectRequest;
import org.sgt.ai.backend.smartfinance.codegroupteste.dto.project.ProjectResponse;
import org.sgt.ai.backend.smartfinance.codegroupteste.dto.project.ProjectStatusUpdateRequest;
import org.sgt.ai.backend.smartfinance.codegroupteste.dto.project.ProjectUpdateRequest;
import org.sgt.ai.backend.smartfinance.codegroupteste.mapper.ProjectMapper;
import org.sgt.ai.backend.smartfinance.codegroupteste.service.ProjectService;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.util.UriComponentsBuilder;

import java.math.BigDecimal;
import java.net.URI;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

/**
 * Testes unitarios de {@link ProjectController}.
 *
 * Estrategia: Mockito puro, sem contexto Spring. O controller delega para
 * {@link ProjectService} e mapeia via {@link ProjectMapper}; dominio e DTOs
 * sao tratados como caixas-pretas (mockados) para nao acoplar o teste as
 * assinaturas concretas. A unica logica propria do controller -- montar o
 * {@link ProjectFilter} a partir dos @RequestParam -- e verificada por captor.
 *
 * Cobertura: os 7 endpoints + o construtor (via @InjectMocks). Sem ramos no
 * controller -> 100% de linhas e branches no JaCoCo.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("ProjectController :: testes unitarios (Mockito puro)")
class ProjectControllerTest {

    @Mock
    private ProjectService projectService;

    @Mock
    private ProjectMapper projectMapper;

    @InjectMocks
    private ProjectController controller;

    private Project project;
    private ProjectResponse response;

    @BeforeEach
    void setUp() {
        // Mockito 5+ (default no Spring Boot 4) usa o inline mock-maker,
        // entao mockar records final (os DTOs) funciona nativamente.
        project = mock(Project.class);
        response = mock(ProjectResponse.class);
    }

    @Test
    @DisplayName("create() retorna 201 Created, com header Location e corpo mapeado")
    void create_deveRetornarCreatedComLocationECorpo() {
        ProjectRequest request = mock(ProjectRequest.class);
        UriComponentsBuilder uriBuilder = UriComponentsBuilder.fromUriString("http://localhost:8080");

        given(projectService.create(request)).willReturn(project);
        given(projectMapper.toResponse(project)).willReturn(response);
        given(response.id()).willReturn(7L);

        ResponseEntity<ProjectResponse> result = controller.create(request, uriBuilder);

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(result.getBody()).isSameAs(response);
        assertThat(result.getHeaders().getLocation())
                .isEqualTo(URI.create("http://localhost:8080/api/v1/projects/7"));

        verify(projectService).create(request);
        verify(projectMapper).toResponse(project);
    }

    @Test
    @DisplayName("list() monta o ProjectFilter com os @RequestParam e mapeia a pagina")
    void list_deveMontarFilterEMapearPagina() {
        String name = "Apollo";
        ProjectStatus status = ProjectStatus.INICIADO;
        Long managerId = 3L;
        BigDecimal minBudget = new BigDecimal("1000.00");
        BigDecimal maxBudget = new BigDecimal("5000.00");
        Pageable pageable = PageRequest.of(0, 20);
        Page<Project> servicePage = new PageImpl<>(List.of(project), pageable, 1);

        given(projectService.list(any(ProjectFilter.class), eq(pageable))).willReturn(servicePage);
        given(projectMapper.toResponse(project)).willReturn(response);

        Page<ProjectResponse> result =
                controller.list(name, status, managerId, minBudget, maxBudget, pageable);

        assertThat(result.getTotalElements()).isEqualTo(1);
        assertThat(result.getContent()).containsExactly(response);

        // Prova que cada @RequestParam foi colocado no campo certo do filtro.
        // AJUSTE: se os componentes do record ProjectFilter tiverem outros nomes,
        // adapte os accessors abaixo.
        ArgumentCaptor<ProjectFilter> filterCaptor = ArgumentCaptor.forClass(ProjectFilter.class);
        verify(projectService).list(filterCaptor.capture(), eq(pageable));
        ProjectFilter captured = filterCaptor.getValue();
        assertThat(captured.name()).isEqualTo(name);
        assertThat(captured.status()).isEqualTo(status);
        assertThat(captured.managerId()).isEqualTo(managerId);
        assertThat(captured.minBudget()).isEqualByComparingTo(minBudget);
        assertThat(captured.maxBudget()).isEqualByComparingTo(maxBudget);

        verify(projectMapper).toResponse(project);
    }

    @Test
    @DisplayName("getById() busca pelo id e devolve o response mapeado")
    void getById_deveRetornarProjetoMapeado() {
        given(projectService.getById(5L)).willReturn(project);
        given(projectMapper.toResponse(project)).willReturn(response);

        ProjectResponse result = controller.getById(5L);

        assertThat(result).isSameAs(response);

        verify(projectService).getById(5L);
        verify(projectMapper).toResponse(project);
    }

    @Test
    @DisplayName("update() delega ao service com id+request e devolve o mapeado")
    void update_deveAtualizarERetornarMapeado() {
        ProjectUpdateRequest request = mock(ProjectUpdateRequest.class);

        given(projectService.update(5L, request)).willReturn(project);
        given(projectMapper.toResponse(project)).willReturn(response);

        ProjectResponse result = controller.update(5L, request);

        assertThat(result).isSameAs(response);

        verify(projectService).update(5L, request);
        verify(projectMapper).toResponse(project);
    }

    @Test
    @DisplayName("delete() retorna 204 No Content, sem corpo e sem tocar o mapper")
    void delete_deveRetornarNoContent() {
        ResponseEntity<Void> result = controller.delete(9L);

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(result.getBody()).isNull();

        verify(projectService).delete(9L);
        verifyNoInteractions(projectMapper);
    }

    @Test
    @DisplayName("changeStatus() repassa o status do request e devolve o mapeado")
    void changeStatus_deveTransicionarERetornarMapeado() {
        ProjectStatusUpdateRequest request = mock(ProjectStatusUpdateRequest.class);
        ProjectStatus novoStatus = ProjectStatus.EM_ANDAMENTO;

        given(request.status()).willReturn(novoStatus);
        given(projectService.changeStatus(5L, novoStatus)).willReturn(project);
        given(projectMapper.toResponse(project)).willReturn(response);

        ProjectResponse result = controller.changeStatus(5L, request);

        assertThat(result).isSameAs(response);

        verify(projectService).changeStatus(5L, novoStatus);
        verify(projectMapper).toResponse(project);
    }

    @Test
    @DisplayName("allocateMembers() retorna 200 OK com o projeto mapeado no corpo")
    void allocateMembers_deveRetornarOkComCorpo() {
        MemberAllocationRequest request = mock(MemberAllocationRequest.class);

        given(projectService.allocateMembers(5L, request)).willReturn(project);
        given(projectMapper.toResponse(project)).willReturn(response);

        ResponseEntity<ProjectResponse> result = controller.allocateMembers(5L, request);

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(result.getBody()).isSameAs(response);

        verify(projectService).allocateMembers(5L, request);
        verify(projectMapper).toResponse(project);
    }
}