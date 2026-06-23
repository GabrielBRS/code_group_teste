package org.sgt.ai.backend.smartfinance.codegroupteste.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

import org.sgt.ai.backend.smartfinance.codegroupteste.domain.enums.ProjectStatus;
import org.sgt.ai.backend.smartfinance.codegroupteste.dto.project.MemberAllocationRequest;
import org.sgt.ai.backend.smartfinance.codegroupteste.dto.project.ProjectFilter;
import org.sgt.ai.backend.smartfinance.codegroupteste.dto.project.ProjectRequest;
import org.sgt.ai.backend.smartfinance.codegroupteste.dto.project.ProjectResponse;
import org.sgt.ai.backend.smartfinance.codegroupteste.dto.project.ProjectStatusUpdateRequest;
import org.sgt.ai.backend.smartfinance.codegroupteste.dto.project.ProjectUpdateRequest;
import org.sgt.ai.backend.smartfinance.codegroupteste.mapper.ProjectMapper;
import org.sgt.ai.backend.smartfinance.codegroupteste.service.ProjectService;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

import java.math.BigDecimal;
import java.net.URI;

@RestController
@RequestMapping("/api/v1/projects")
@Tag(name = "Projetos", description = "Gestao do ciclo de vida dos projetos do portfolio")
public class ProjectController {

    private final ProjectService projectService;
    private final ProjectMapper projectMapper;

    public ProjectController(ProjectService projectService, ProjectMapper projectMapper) {
        this.projectService = projectService;
        this.projectMapper = projectMapper;
    }

    @PostMapping
    @Operation(summary = "Cria um novo projeto (status inicial: EM_ANALISE)")
    public ResponseEntity<ProjectResponse> create(@Valid @RequestBody ProjectRequest request,
                                                  UriComponentsBuilder uriBuilder) {
        ProjectResponse response = projectMapper.toResponse(projectService.create(request));
        URI location = uriBuilder.path("/api/v1/projects/{id}")
                .buildAndExpand(response.id()).toUri();
        return ResponseEntity.created(location).body(response);
    }

    @GetMapping
    @Operation(summary = "Lista projetos com paginacao e filtros")
    public Page<ProjectResponse> list(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) ProjectStatus status,
            @RequestParam(required = false) Long managerId,
            @RequestParam(required = false) BigDecimal minBudget,
            @RequestParam(required = false) BigDecimal maxBudget,
            @ParameterObject Pageable pageable) {
        ProjectFilter filter = new ProjectFilter(name, status, managerId, minBudget, maxBudget);
        return projectService.list(filter, pageable).map(projectMapper::toResponse);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Busca um projeto por id")
    public ProjectResponse getById(@PathVariable Long id) {
        return projectMapper.toResponse(projectService.getById(id));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Atualiza os dados de um projeto")
    public ProjectResponse update(@PathVariable Long id,
                                  @Valid @RequestBody ProjectUpdateRequest request) {
        return projectMapper.toResponse(projectService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Exclui um projeto (bloqueado para iniciado/em andamento/encerrado)")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        projectService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Transiciona o status do projeto respeitando a sequencia logica")
    public ProjectResponse changeStatus(@PathVariable Long id,
                                        @Valid @RequestBody ProjectStatusUpdateRequest request) {
        return projectMapper.toResponse(projectService.changeStatus(id, request.status()));
    }

    @PostMapping("/{id}/members")
    @Operation(summary = "Aloca membros ao projeto (1 a 10; apenas funcionarios)")
    public ResponseEntity<ProjectResponse> allocateMembers(
            @PathVariable Long id,
            @Valid @RequestBody MemberAllocationRequest request) {
        ProjectResponse response = projectMapper.toResponse(
                projectService.allocateMembers(id, request));
        return ResponseEntity.status(HttpStatus.OK).body(response);
    }
}
