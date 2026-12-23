package com.peyzaj.peyzajtakipserver.converter;

import com.peyzaj.peyzajtakipserver.Dtos.ProjectDto;
import com.peyzaj.peyzajtakipserver.entity.ProductEntity;
import com.peyzaj.peyzajtakipserver.entity.ProjectEntity;
import com.peyzaj.peyzajtakipserver.entity.User;
import com.peyzaj.peyzajtakipserver.enums.ProjectPeriod;
import com.peyzaj.peyzajtakipserver.enums.ProjectStatus;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ProjectConverter {

    public ProjectDto toDto(ProjectEntity project) {
        if (project == null) return null;
        User assignedUser = project.getAssignedUser();
        ProductEntity product = project.getProduct();
        return ProjectDto.builder()
                .id(project.getId())
                .name(project.getName())
                .description(project.getDescription())
                .address(project.getAddress())
                .scheduledDateTime(project.getScheduledDateTime())
                .completedDateTime(project.getCompletedDateTime())
                .lastCompletedDateTime(project.getLastCompletedDateTime())
                .status(project.getStatus())
                .period(project.getPeriod())
                .periodInterval(project.getPeriodInterval())
                .periodUnit(project.getPeriodUnit())
                .periodEndDate(project.getPeriodEndDate())
                .parentProjectId(project.getParentProjectId())
                .assignedUserId(assignedUser == null ? null : assignedUser.getId())
                .assignedUserEmail(assignedUser == null ? null : assignedUser.getEmail())
                .assignedUserFullName(assignedUser == null ? null : assignedUser.getFullName())
                .productId(product == null ? null : product.getId())
                .productName(product == null ? null : product.getName())
                .build();
    }

    public List<ProjectDto> toDtoList(List<ProjectEntity> projects) {
        return projects.stream().map(this::toDto).toList();
    }

    public ProjectEntity toEntity(ProjectDto dto, User assignedUser, ProductEntity product) {
        ProjectEntity project = new ProjectEntity();
        updateEntity(project, dto, assignedUser, product);
        return project;
    }

    public void updateEntity(ProjectEntity project, ProjectDto dto, User assignedUser, ProductEntity product) {
        project.setName(dto.getName().trim());
        project.setDescription(dto.getDescription());
        project.setAddress(dto.getAddress());
        project.setScheduledDateTime(dto.getScheduledDateTime());
        project.setCompletedDateTime(dto.getCompletedDateTime());
        if (dto.getLastCompletedDateTime() != null) {
            project.setLastCompletedDateTime(dto.getLastCompletedDateTime());
        }
        project.setStatus(dto.getStatus() == null ? ProjectStatus.PLANNED : dto.getStatus());
        project.setPeriod(dto.getPeriod() == null ? ProjectPeriod.NONE : dto.getPeriod());
        boolean custom = dto.getPeriod() == ProjectPeriod.CUSTOM;
        project.setPeriodInterval(custom ? dto.getPeriodInterval() : null);
        project.setPeriodUnit(custom ? dto.getPeriodUnit() : null);
        project.setPeriodEndDate(dto.getPeriodEndDate());
        project.setAssignedUser(assignedUser);
        project.setProduct(product);
    }
}
