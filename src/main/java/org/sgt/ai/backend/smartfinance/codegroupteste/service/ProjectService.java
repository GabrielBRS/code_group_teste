package org.sgt.ai.backend.smartfinance.codegroupteste.service;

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
import org.sgt.ai.backend.smartfinance.codegroupteste.repository.ProjectSpecifications;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Orquestra o ciclo de vida de projetos e concentra as regras de negocio:
 * transicao de status, regra de exclusao e alocacao de membros.
 */
@Service
public class ProjectService {

    static final int MIN_MEMBERS = 1;
    static final int MAX_MEMBERS = 10;
    static final int MAX_ACTIVE_ALLOCATIONS_PER_MEMBER = 3;

    /** Status que NAO contam como alocacao "ativa" do membro. */
    static final Set<ProjectStatus> INACTIVE_STATUSES =
            Set.of(ProjectStatus.ENCERRADO, ProjectStatus.CANCELADO);

    private final ProjectRepository projectRepository;
    private final MemberProvider memberProvider;

    public ProjectService(ProjectRepository projectRepository, MemberProvider memberProvider) {
        this.projectRepository = projectRepository;
        this.memberProvider = memberProvider;
    }

    @Transactional
    public Project create(ProjectRequest request) {
        validateDates(request.startDate(), request.expectedEndDate());
        Member manager = memberProvider.getById(request.managerId());

        Project project = new Project();
        project.setName(request.name());
        project.setStartDate(request.startDate());
        project.setExpectedEndDate(request.expectedEndDate());
        project.setTotalBudget(request.totalBudget());
        project.setDescription(request.description());
        project.setManager(manager);
        project.setStatus(ProjectStatus.initial());

        return projectRepository.save(project);
    }

    @Transactional(readOnly = true)
    public Project getById(Long id) {
        return projectRepository.findById(id)
                .orElseThrow(() -> ResourceNotFoundException.of("Projeto", id));
    }

    @Transactional(readOnly = true)
    public Page<Project> list(ProjectFilter filter, Pageable pageable) {
        return projectRepository.findAll(ProjectSpecifications.fromFilter(filter), pageable);
    }

    @Transactional
    public Project update(Long id, ProjectUpdateRequest request) {
        validateDates(request.startDate(), request.expectedEndDate());
        Project project = getByIdWithMembers(id);   // <-- aqui tambem
        Member manager = memberProvider.getById(request.managerId());

        project.setName(request.name());
        project.setStartDate(request.startDate());
        project.setExpectedEndDate(request.expectedEndDate());
        project.setTotalBudget(request.totalBudget());
        project.setDescription(request.description());
        project.setManager(manager);

        return projectRepository.save(project);
    }

    /**
     * Exclusao bloqueada quando o projeto esta iniciado, em andamento ou encerrado.
     */
    @Transactional
    public void delete(Long id) {
        Project project = getById(id);
        if (project.getStatus().blocksDeletion()) {
            throw new BusinessRuleException(
                    "Projeto com status " + project.getStatus() + " nao pode ser excluido.");
        }
        projectRepository.delete(project);
    }

    @Transactional(readOnly = true)
    public Project getByIdWithMembers(Long id) {
        return projectRepository.findWithMembersById(id)
                .orElseThrow(() -> ResourceNotFoundException.of("Projeto", id));
    }

    /**
     * Transicao de status respeitando a sequencia logica (sem pular etapas).
     * Ao encerrar, registra a data real de termino se ainda nao houver uma.
     */
    @Transactional
    public Project changeStatus(Long id, ProjectStatus target) {
        Project project = getByIdWithMembers(id);   // <-- carrega members + manager via fetch join
        ProjectStatus current = project.getStatus();
        if (!current.canTransitionTo(target)) {
            throw new InvalidStatusTransitionException(current, target);
        }
        project.setStatus(target);
        if (target == ProjectStatus.ENCERRADO && project.getActualEndDate() == null) {
            project.setActualEndDate(LocalDate.now());
        }
        return projectRepository.save(project);
        // forEach removido — o EntityGraph ja trouxe tudo inicializado
    }

    /**
     * Define o conjunto de membros do projeto (semantica de substituicao).
     * Regras aplicadas:
     * <ul>
     *   <li>entre 1 e 10 membros;</li>
     *   <li>apenas membros com atribuicao "funcionario";</li>
     *   <li>nenhum membro pode ultrapassar 3 alocacoes ativas
     *       (status diferente de encerrado/cancelado).</li>
     * </ul>
     */
    @Transactional
    public Project allocateMembers(Long id, MemberAllocationRequest request) {
        Project project = getById(id);

        List<Long> distinctIds = request.memberIds().stream().distinct().toList();
        if (distinctIds.size() < MIN_MEMBERS || distinctIds.size() > MAX_MEMBERS) {
            throw new BusinessRuleException(
                    "Um projeto deve ter entre " + MIN_MEMBERS + " e " + MAX_MEMBERS
                            + " membros alocados.");
        }

        List<Member> members = memberProvider.getByIds(distinctIds);
        Set<Member> allocation = new LinkedHashSet<>();

        for (Member member : members) {
            if (!member.isFuncionario()) {
                throw new BusinessRuleException(
                        "Membro " + member.getId() + " (" + member.getName()
                                + ") nao tem atribuicao 'funcionario' e nao pode ser alocado.");
            }
            long activeAllocations = projectRepository.countActiveAllocations(
                    member.getId(), project.getId(), INACTIVE_STATUSES);
            if (activeAllocations >= MAX_ACTIVE_ALLOCATIONS_PER_MEMBER) {
                throw new BusinessRuleException(
                        "Membro " + member.getId() + " ja esta alocado em "
                                + activeAllocations + " projetos ativos (maximo "
                                + MAX_ACTIVE_ALLOCATIONS_PER_MEMBER + ").");
            }
            allocation.add(member);
        }

        project.setMembers(allocation);
        return projectRepository.save(project);
    }

    private void validateDates(LocalDate start, LocalDate expectedEnd) {
        if (start != null && expectedEnd != null && expectedEnd.isBefore(start)) {
            throw new BusinessRuleException(
                    "A previsao de termino nao pode ser anterior a data de inicio.");
        }
    }
}
