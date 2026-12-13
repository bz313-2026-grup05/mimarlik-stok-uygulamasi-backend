package com.peyzaj.peyzajtakipserver.controller;

import com.peyzaj.peyzajtakipserver.Dtos.ProjectDto;
import com.peyzaj.peyzajtakipserver.enums.ProjectStatus;
import com.peyzaj.peyzajtakipserver.service.ProjectService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/treatments")
public class TreatmentController {

    private final ProjectService projectService;

    /** İlaçlama/bakım görevi tamamlandı olarak işaretlenir; completedDateTime sunucu saatidir. */
    @PostMapping("/{id}")
    public ResponseEntity<ProjectDto> complete(@PathVariable Long id) {
        return ResponseEntity.ok(projectService.updateStatus(id, ProjectStatus.COMPLETED));
    }
}
