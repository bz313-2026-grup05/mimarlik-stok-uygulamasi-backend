package com.peyzaj.peyzajtakipserver.service.Impl;

import com.peyzaj.peyzajtakipserver.Dtos.NotificationDto;
import com.peyzaj.peyzajtakipserver.Dtos.ProjectDto;
import com.peyzaj.peyzajtakipserver.Dtos.ProjectSummaryDto;
import com.peyzaj.peyzajtakipserver.converter.ProjectConverter;
import com.peyzaj.peyzajtakipserver.entity.ProjectEntity;
import com.peyzaj.peyzajtakipserver.entity.User;
import com.peyzaj.peyzajtakipserver.enums.NotificationType;
import com.peyzaj.peyzajtakipserver.enums.ProjectStatus;
import com.peyzaj.peyzajtakipserver.repository.ProjectRepository;
import com.peyzaj.peyzajtakipserver.repository.UserRepository;
import com.peyzaj.peyzajtakipserver.service.NotificationService;
import com.peyzaj.peyzajtakipserver.service.ProjectService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProjectServiceImpl implements ProjectService {

    private static final int NAME_MAX_LENGTH = 200;
    private static final int DESCRIPTION_MAX_LENGTH = 1000;
    private static final int ADDRESS_MAX_LENGTH = 500;

    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;
    private final ProjectConverter projectConverter;
    private final NotificationService notificationService;

    @Override
    @Transactional
    public ProjectDto create(ProjectDto dto) {
        validate(dto);
        User assignedUser = findUser(dto.getAssignedUserId());
        ProjectEntity project = projectConverter.toEntity(dto, assignedUser);
        applyCompletedDateTime(project);
        ProjectEntity saved = projectRepository.save(project);
        notifyAssignment(saved, "Yeni bakım planlandı");
        return projectConverter.toDto(saved);
    }

    @Override
    public ProjectDto getById(Long id) {
        return projectConverter.toDto(findProject(id));
    }

    @Override
    public List<ProjectDto> getAll() {
        return projectConverter.toDtoList(projectRepository.findAllByIsDeletedFalseOrderByScheduledDateTimeAsc());
    }

    @Override
    public List<ProjectDto> getAllByStatus(ProjectStatus status) {
        if (status == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Durum (status) zorunludur.");
        }
        return projectConverter.toDtoList(
                projectRepository.findAllByStatusAndIsDeletedFalseOrderByScheduledDateTimeAsc(status));
    }

    @Override
    public List<ProjectDto> getAllByAssignedUserId(Long assignedUserId) {
        findUser(assignedUserId);
        return projectConverter.toDtoList(
                projectRepository.findAllByAssignedUser_IdAndIsDeletedFalseOrderByScheduledDateTimeAsc(assignedUserId));
    }

    @Override
    public ProjectSummaryDto getSummary() {
        LocalDate today = LocalDate.now();
        LocalDateTime todayStart = today.atStartOfDay();
        LocalDateTime todayEnd = today.atTime(LocalTime.of(23, 59, 59));

        LocalDateTime weekStart = today.with(DayOfWeek.MONDAY).atStartOfDay();
        LocalDateTime weekEnd = today.with(DayOfWeek.SUNDAY).atTime(LocalTime.of(23, 59, 59));

        long todayCount = projectRepository
                .countByScheduledDateTimeBetweenAndStatusNotAndIsDeletedFalse(
                        todayStart, todayEnd, ProjectStatus.COMPLETED);
        long weekCount = projectRepository
                .countByScheduledDateTimeBetweenAndStatusNotAndIsDeletedFalse(
                        weekStart, weekEnd, ProjectStatus.COMPLETED);

        return new ProjectSummaryDto(todayCount, weekCount);
    }

    @Override
    public List<ProjectDto> getToday() {
        LocalDate today = LocalDate.now();
        return projectConverter.toDtoList(
                projectRepository.findAllByScheduledDateTimeBetweenAndIsDeletedFalseOrderByScheduledDateTimeAsc(
                        today.atStartOfDay(),
                        today.atTime(LocalTime.of(23, 59, 59))
                )
        );
    }

    @Override
    public List<ProjectDto> getUpcoming() {
        LocalDateTime endOfToday = LocalDate.now().atTime(LocalTime.of(23, 59, 59));
        return projectConverter.toDtoList(
                projectRepository.findAllByScheduledDateTimeAfterAndStatusNotAndIsDeletedFalseOrderByScheduledDateTimeAsc(
                        endOfToday,
                        ProjectStatus.COMPLETED
                )
        );
    }

    @Override
    public List<ProjectDto> getCompleted() {
        return projectConverter.toDtoList(
                projectRepository.findAllByStatusAndIsDeletedFalseOrderByScheduledDateTimeAsc(
                        ProjectStatus.COMPLETED
                )
        );
    }

    @Override
    @Transactional
    public ProjectDto update(Long id, ProjectDto dto) {
        validate(dto);
        ProjectEntity project = findProject(id);
        Long oldAssignedUserId = project.getAssignedUser() == null ? null : project.getAssignedUser().getId();

        User assignedUser = findUser(dto.getAssignedUserId());
        projectConverter.updateEntity(project, dto, assignedUser);
        applyCompletedDateTime(project);

        if (!Objects.equals(oldAssignedUserId, assignedUser.getId())) {
            notifyAssignment(project, "Bakım size atandı");
        }
        return projectConverter.toDto(project);
    }

    @Override
    @Transactional
    public ProjectDto updateStatus(Long id, ProjectStatus status) {
        if (status == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Durum (status) zorunludur.");
        }
        ProjectEntity project = findProject(id);
        project.setStatus(status);
        applyCompletedDateTime(project);
        return projectConverter.toDto(project);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        findProject(id).setIsDeleted(true);
    }

    // ---------- yardımcı metotlar ----------

    private ProjectEntity findProject(Long id) {
        if (id == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Proje id zorunludur.");
        }
        return projectRepository.findByIdAndIsDeletedFalse(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Proje bulunamadı. id: " + id));
    }

    private User findUser(Long userId) {
        if (userId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Atanan çalışan id (assignedUserId) zorunludur.");
        }
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Çalışan bulunamadı. id: " + userId));
    }

    // Durum COMPLETED olduğunda tamamlanma tarihi otomatik set edilir, değilse temizlenir.
    private void applyCompletedDateTime(ProjectEntity project) {
        if (project.getStatus() == ProjectStatus.COMPLETED) {
            if (project.getCompletedDateTime() == null) {
                project.setCompletedDateTime(LocalDateTime.now());
            }
        } else {
            project.setCompletedDateTime(null);
        }
    }

    // Projeye atanan çalışana MAINTENANCE_TIME bildirimi gönderir (yeni planlama / yeniden atama).
    private void notifyAssignment(ProjectEntity project, String title) {
        NotificationDto notificationDto = NotificationDto.builder()
                .userId(project.getAssignedUser().getId())
                .title(title)
                .message(buildNotificationMessage(project))
                .type(NotificationType.MAINTENANCE_TIME)
                .projectId(project.getId())
                .build();
        notificationService.create(notificationDto);
    }

    private String buildNotificationMessage(ProjectEntity project) {
        String base = project.getName() + " - " + project.getScheduledDateTime();
        return project.getDescription() == null || project.getDescription().isBlank()
                ? base
                : base + " (" + project.getDescription() + ")";
    }

    private void validate(ProjectDto dto) {
        if (dto == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Proje bilgileri boş olamaz.");
        }
        if (dto.getName() == null || dto.getName().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Proje adı zorunludur.");
        }
        if (dto.getName().trim().length() > NAME_MAX_LENGTH) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Proje adı en fazla " + NAME_MAX_LENGTH + " karakter olabilir.");
        }
        if (dto.getScheduledDateTime() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Planlanan tarih (scheduledDateTime) zorunludur.");
        }
        if (dto.getAssignedUserId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Atanan çalışan id (assignedUserId) zorunludur.");
        }
        if (dto.getDescription() != null && dto.getDescription().length() > DESCRIPTION_MAX_LENGTH) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Açıklama en fazla " + DESCRIPTION_MAX_LENGTH + " karakter olabilir.");
        }
        if (dto.getAddress() != null && dto.getAddress().length() > ADDRESS_MAX_LENGTH) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Adres en fazla " + ADDRESS_MAX_LENGTH + " karakter olabilir.");
        }
    }
}
