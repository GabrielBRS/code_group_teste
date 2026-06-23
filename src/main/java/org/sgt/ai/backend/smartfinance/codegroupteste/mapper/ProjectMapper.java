package org.sgt.ai.backend.smartfinance.codegroupteste.mapper;

import org.sgt.ai.backend.smartfinance.codegroupteste.domain.Project;
import org.sgt.ai.backend.smartfinance.codegroupteste.dto.member.MemberResponse;
import org.sgt.ai.backend.smartfinance.codegroupteste.dto.project.ProjectResponse;
import org.sgt.ai.backend.smartfinance.codegroupteste.service.RiskClassificationService;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;

@Component
public class ProjectMapper {

    private final MemberMapper memberMapper;
    private final RiskClassificationService riskClassificationService;

    public ProjectMapper(MemberMapper memberMapper,
                         RiskClassificationService riskClassificationService) {
        this.memberMapper = memberMapper;
        this.riskClassificationService = riskClassificationService;
    }

    public ProjectResponse toResponse(Project project) {
        List<MemberResponse> members = project.getMembers().stream()
                .sorted(Comparator.comparing(m -> m.getId() == null ? Long.MAX_VALUE : m.getId()))
                .map(memberMapper::toResponse)
                .toList();

        return new ProjectResponse(
                project.getId(),
                project.getName(),
                project.getStartDate(),
                project.getExpectedEndDate(),
                project.getActualEndDate(),
                project.getTotalBudget(),
                project.getDescription(),
                project.getStatus(),
                riskClassificationService.classify(project),
                memberMapper.toResponse(project.getManager()),
                members
        );
    }
}
