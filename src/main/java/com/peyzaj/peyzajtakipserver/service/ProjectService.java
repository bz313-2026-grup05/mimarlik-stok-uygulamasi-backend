package com.peyzaj.peyzajtakipserver.service;

import com.peyzaj.peyzajtakipserver.Dtos.ProjectDto;
import com.peyzaj.peyzajtakipserver.Dtos.ProjectSummaryDto;
import com.peyzaj.peyzajtakipserver.enums.ProjectStatus;

import java.util.List;

public interface ProjectService {
    ProjectDto create(ProjectDto projectDto);
    ProjectDto getById(Long id);
    List<ProjectDto> getAll();
    List<ProjectDto> getAllByStatus(ProjectStatus status);
    List<ProjectDto> getAllByAssignedUserId(Long assignedUserId);
    List<ProjectDto> getAllByProductId(Long productId);
    ProjectSummaryDto getSummary();
    List<ProjectDto> getToday();
    List<ProjectDto> getUpcoming();
    List<ProjectDto> getCompleted();
    ProjectDto update(Long id, ProjectDto projectDto);
    ProjectDto updateStatus(Long id, ProjectStatus status);
    ProjectDto stopPeriod(Long id);
    void delete(Long id);

    void notifyOverdue();
}
