package com.peyzaj.peyzajtakipserver.converter;

import com.peyzaj.peyzajtakipserver.Dtos.ProjectDto;
import com.peyzaj.peyzajtakipserver.entity.ProjectEntity;
import com.peyzaj.peyzajtakipserver.entity.User;
import com.peyzaj.peyzajtakipserver.enums.ProjectStatus;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ProjectConverter {

    public ProjectDto toDto(ProjectEntity project) {
        if (project == null) return null;
        User assignedUser = project.getAssignedUser();
        return ProjectDto.builder()
                .id(project.getId())
                .name(project.getName())
                .description(project.getDescription())
                .address(project.getAddress())
                .scheduledDateTime(project.getScheduledDateTime())
                .completedDateTime(project.getCompletedDateTime())
                .status(project.getStatus())
                .assignedUserId(assignedUser == null ? null : assignedUser.getId())
                .assignedUserEmail(assignedUser == null ? null : assignedUser.getEmail())
                .assignedUserFullName(assignedUser == null ? null : assignedUser.getFullName())
                .build();
    }

    public List<ProjectDto> toDtoList(List<ProjectEntity> projects) {
        return projects.stream().map(this::toDto).toList();
    }

    public ProjectEntity toEntity(ProjectDto dto, User assignedUser) {
        ProjectEntity project = new ProjectEntity();
        updateEntity(project, dto, assignedUser);
        return project;
    }

    public void updateEntity(ProjectEntity project, ProjectDto dto, User assignedUser) {
        project.setName(dto.getName().trim());
        project.setDescription(dto.getDescription());
        project.setAddress(dto.getAddress());
        project.setScheduledDateTime(dto.getScheduledDateTime());
        project.setCompletedDateTime(dto.getCompletedDateTime());
        project.setStatus(dto.getStatus() == null ? ProjectStatus.PLANNED : dto.getStatus());
        project.setAssignedUser(assignedUser);
    }
}
