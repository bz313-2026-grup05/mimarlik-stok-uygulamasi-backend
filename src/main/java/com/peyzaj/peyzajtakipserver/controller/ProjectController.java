package com.peyzaj.peyzajtakipserver.controller;

import com.peyzaj.peyzajtakipserver.Dtos.ProjectDto;
import com.peyzaj.peyzajtakipserver.Dtos.ProjectSummaryDto;
import com.peyzaj.peyzajtakipserver.enums.ProjectStatus;
import com.peyzaj.peyzajtakipserver.service.ProjectService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/projects")
public class ProjectController {

    private final ProjectService projectService;

    public ProjectController(ProjectService projectService) {
        this.projectService = projectService;
    }

    /** Bakım ekranındaki "Bugün" ve "Bu hafta" özet kartları. */
    @GetMapping("/summary")
    public ProjectSummaryDto getSummary() {
        return projectService.getSummary();
    }

    /** "Bugün" sekmesi. */
    @GetMapping("/today")
    public List<ProjectDto> getToday() {
        return projectService.getToday();
    }

    /** "Yaklaşan" sekmesi. */
    @GetMapping("/upcoming")
    public List<ProjectDto> getUpcoming() {
        return projectService.getUpcoming();
    }

    /** "Tamamlanan" sekmesi. */
    @GetMapping("/completed")
    public List<ProjectDto> getCompleted() {
        return projectService.getCompleted();
    }

    /** Tüm bakımlar veya isteğe bağlı status / assignedUserId / productId filtresi. */
    @GetMapping
    public List<ProjectDto> getAll(
            @RequestParam(required = false) ProjectStatus status,
            @RequestParam(required = false) Long assignedUserId,
            @RequestParam(required = false) Long productId) {
        if (status != null) {
            return projectService.getAllByStatus(status);
        }
        if (assignedUserId != null) {
            return projectService.getAllByAssignedUserId(assignedUserId);
        }
        if (productId != null) {
            return projectService.getAllByProductId(productId);
        }
        return projectService.getAll();
    }

    @GetMapping("/{id}")
    public ProjectDto getById(@PathVariable Long id) {
        return projectService.getById(id);
    }

    /** "+ Bakım ekle" butonu: sadece Admin (periyodik veya tek seferlik). */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public ProjectDto create(@RequestBody ProjectDto projectDto) {
        return projectService.create(projectDto);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ProjectDto update(@PathVariable Long id, @RequestBody ProjectDto projectDto) {
        return projectService.update(id, projectDto);
    }

    /** Bakım durumunu güncelleme: Admin veya bakımın atandığı çalışan (serviste denetlenir). */
    @PatchMapping("/{id}/status")
    public ProjectDto updateStatus(@PathVariable Long id, @RequestParam ProjectStatus status) {
        return projectService.updateStatus(id, status);
    }

    /** Periyodik tekrarlamayı durdurma: sadece Admin. */
    @PatchMapping("/{id}/stop-period")
    @PreAuthorize("hasRole('ADMIN')")
    public ProjectDto stopPeriod(@PathVariable Long id) {
        return projectService.stopPeriod(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void delete(@PathVariable Long id) {
        projectService.delete(id);
    }
}
