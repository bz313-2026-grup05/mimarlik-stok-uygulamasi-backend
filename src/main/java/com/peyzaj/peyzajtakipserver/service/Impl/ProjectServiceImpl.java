package com.peyzaj.peyzajtakipserver.service.Impl;

import com.peyzaj.peyzajtakipserver.Dtos.NotificationDto;
import com.peyzaj.peyzajtakipserver.Dtos.ProjectDto;
import com.peyzaj.peyzajtakipserver.Dtos.ProjectSummaryDto;
import com.peyzaj.peyzajtakipserver.converter.ProjectConverter;
import com.peyzaj.peyzajtakipserver.entity.ProductEntity;
import com.peyzaj.peyzajtakipserver.entity.ProjectEntity;
import com.peyzaj.peyzajtakipserver.entity.User;
import com.peyzaj.peyzajtakipserver.enums.NotificationType;
import com.peyzaj.peyzajtakipserver.enums.ProjectPeriod;
import com.peyzaj.peyzajtakipserver.enums.ProjectStatus;
import com.peyzaj.peyzajtakipserver.enums.Role;
import com.peyzaj.peyzajtakipserver.repository.ProductRepository;
import com.peyzaj.peyzajtakipserver.repository.ProjectRepository;
import com.peyzaj.peyzajtakipserver.repository.UserRepository;
import com.peyzaj.peyzajtakipserver.service.NotificationService;
import com.peyzaj.peyzajtakipserver.service.ProjectService;
import com.peyzaj.peyzajtakipserver.util.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProjectServiceImpl implements ProjectService {

    private static final int NAME_MAX_LENGTH = 200;
    private static final int DESCRIPTION_MAX_LENGTH = 1000;
    private static final int ADDRESS_MAX_LENGTH = 500;
    private static final int PERIOD_INTERVAL_MAX = 365;
    private static final DateTimeFormatter NOTIFICATION_DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final ProjectConverter projectConverter;
    private final NotificationService notificationService;

    @Override
    @Transactional
    public ProjectDto create(ProjectDto dto) {
        validate(dto);
        User assignedUser = findUser(dto.getAssignedUserId());
        requireActive(assignedUser);
        ProductEntity product = findProduct(dto.getProductId());
        ProjectEntity project = projectConverter.toEntity(dto, assignedUser, product);
        applyCompletedDateTime(project);
        ProjectEntity saved = projectRepository.save(project);
        notifyAssignment(saved, "Yeni bakım planlandı");

        if (saved.getStatus() == ProjectStatus.COMPLETED) {
            scheduleNextOccurrenceIfNeeded(saved);
        }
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
    public List<ProjectDto> getAllByProductId(Long productId) {
        if (productId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ürün id (productId) zorunludur.");
        }
        findProduct(productId);
        return projectConverter.toDtoList(
                projectRepository.findAllByProduct_IdAndIsDeletedFalseOrderByScheduledDateTimeAsc(productId));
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
        ProjectEntity project = lockProject(id);
        boolean wasCompleted = project.getStatus() == ProjectStatus.COMPLETED;
        LocalDateTime oldScheduled = project.getScheduledDateTime();
        Long oldAssignedUserId = project.getAssignedUser() == null ? null : project.getAssignedUser().getId();

        User assignedUser = findUser(dto.getAssignedUserId());
        requireActive(assignedUser);
        ProductEntity product = findProduct(dto.getProductId());
        projectConverter.updateEntity(project, dto, assignedUser, product);
        applyCompletedDateTime(project);

        if (!oldScheduled.equals(project.getScheduledDateTime())) {
            project.setOverdueNotifiedAt(null);
        }
        if (!Objects.equals(oldAssignedUserId, assignedUser.getId())) {
            notifyAssignment(project, "Bakım size atandı");
        }
        if (!wasCompleted && project.getStatus() == ProjectStatus.COMPLETED) {
            scheduleNextOccurrenceIfNeeded(project);
        }
        return projectConverter.toDto(project);
    }

    @Override
    @Transactional
    public ProjectDto updateStatus(Long id, ProjectStatus status) {
        if (status == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Durum (status) zorunludur.");
        }
        ProjectEntity project = lockProject(id);
        boolean wasCompleted = project.getStatus() == ProjectStatus.COMPLETED;
        requireCanChangeStatus(project, wasCompleted);
        project.setStatus(status);
        applyCompletedDateTime(project);

        if (!wasCompleted && status == ProjectStatus.COMPLETED) {
            scheduleNextOccurrenceIfNeeded(project);
        }
        return projectConverter.toDto(project);
    }

    @Override
    @Transactional
    public ProjectDto stopPeriod(Long id) {
        ProjectEntity project = findProject(id);
        project.setPeriod(ProjectPeriod.NONE);
        project.setPeriodInterval(null);
        project.setPeriodUnit(null);
        project.setPeriodEndDate(null);
        return projectConverter.toDto(project);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        findProject(id).setIsDeleted(true);
    }

    /** Günü geçen açık bakımlar tamamlanmış sayılmaz; görevliye bir kez "gecikti" bildirimi gider. */
    @Scheduled(initialDelay = 60_000, fixedDelay = 3_600_000)
    @Transactional
    @Override
    public void notifyOverdue() {
        List<ProjectEntity> overdue = projectRepository
                .findAllByScheduledDateTimeBeforeAndStatusNotAndOverdueNotifiedAtIsNullAndIsDeletedFalse(
                        LocalDate.now().atStartOfDay(), ProjectStatus.COMPLETED);
        for (ProjectEntity project : overdue) {
            project.setOverdueNotifiedAt(LocalDateTime.now());
            notifyAssignment(project, "Bakım gecikti");
        }
    }

    // ---------- yardımcı metotlar ----------

    private void scheduleNextOccurrenceIfNeeded(ProjectEntity completedProject) {
        ProjectPeriod period = completedProject.getPeriod();
        if (period == null || period == ProjectPeriod.NONE) {
            return;
        }

        LocalDateTime nextScheduled = period.nextDateTime(completedProject.getScheduledDateTime(),
                completedProject.getPeriodInterval(), completedProject.getPeriodUnit());
        if (nextScheduled == null) {
            return;
        }

        if (completedProject.getPeriodEndDate() != null
                && nextScheduled.toLocalDate().isAfter(completedProject.getPeriodEndDate())) {
            return;
        }

        Long rootId = completedProject.getParentProjectId() != null
                ? completedProject.getParentProjectId() : completedProject.getId();
        // Tamamlama geri alınıp tekrarlanırsa sonraki bakım ikinci kez oluşturulmaz
        if ((completedProject.getNextProjectId() != null
                && projectRepository.existsByIdAndIsDeletedFalse(completedProject.getNextProjectId()))
                || projectRepository.existsByParentProjectIdAndScheduledDateTimeAndIsDeletedFalse(rootId, nextScheduled)) {
            return;
        }

        ProjectEntity nextProject = new ProjectEntity();
        nextProject.setName(completedProject.getName());
        nextProject.setDescription(completedProject.getDescription());
        nextProject.setAddress(completedProject.getAddress());
        nextProject.setScheduledDateTime(nextScheduled);
        nextProject.setLastCompletedDateTime(completedProject.getCompletedDateTime());
        nextProject.setStatus(ProjectStatus.PLANNED);
        nextProject.setPeriod(period);
        nextProject.setPeriodInterval(completedProject.getPeriodInterval());
        nextProject.setPeriodUnit(completedProject.getPeriodUnit());
        nextProject.setPeriodEndDate(completedProject.getPeriodEndDate());
        nextProject.setParentProjectId(
                completedProject.getParentProjectId() != null
                        ? completedProject.getParentProjectId()
                        : completedProject.getId());
        nextProject.setAssignedUser(completedProject.getAssignedUser());
        nextProject.setProduct(completedProject.getProduct());

        ProjectEntity savedNext = projectRepository.save(nextProject);
        completedProject.setNextProjectId(savedNext.getId());
        notifyAssignment(savedNext, "Periyodik bakım planlandı");
    }

    /** Yönetici her bakımın, çalışan yalnızca kendisine atanmış açık bakımın durumunu değiştirebilir. */
    private static void requireCanChangeStatus(ProjectEntity project, boolean completed) {
        User current = CurrentUser.require();
        if (current.getRole() == Role.ADMIN) {
            return;
        }
        if (!current.getId().equals(project.getAssignedUser().getId())) {
            throw new AccessDeniedException("Yalnızca size atanmış bakımların durumunu değiştirebilirsiniz.");
        }
        if (completed) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Tamamlanmış bakımın durumunu yalnızca yönetici değiştirebilir.");
        }
    }

    private ProjectEntity lockProject(Long id) {
        return projectRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Proje bulunamadı. id: " + id));
    }

    private void requireActive(User user) {
        if (!user.isEnabled()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    user.getFullName() + " pasif durumda, bakım atanamaz.");
        }
    }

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

    private ProductEntity findProduct(Long productId) {
        if (productId == null) {
            return null;
        }
        return productRepository.findByIdAndIsDeletedFalse(productId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Ürün bulunamadı. id: " + productId));
    }

    private void applyCompletedDateTime(ProjectEntity project) {
        if (project.getStatus() == ProjectStatus.COMPLETED) {
            if (project.getCompletedDateTime() == null) {
                project.setCompletedDateTime(LocalDateTime.now());
            }
        } else {
            project.setCompletedDateTime(null);
        }
    }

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
        String productPart = project.getProduct() != null ? " [" + project.getProduct().getName() + "]" : "";
        String base = project.getName() + productPart + " - " + project.getScheduledDateTime().format(NOTIFICATION_DATE);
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
        if (dto.getPeriod() == ProjectPeriod.CUSTOM
                && (dto.getPeriodUnit() == null || dto.getPeriodInterval() == null
                || dto.getPeriodInterval() < 1 || dto.getPeriodInterval() > PERIOD_INTERVAL_MAX)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Özel periyot için birim ve 1-" + PERIOD_INTERVAL_MAX + " arası bir aralık girilmelidir.");
        }
        if (dto.getPeriodEndDate() != null
                && dto.getPeriodEndDate().isBefore(dto.getScheduledDateTime().toLocalDate())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Periyot bitiş tarihi planlanan tarihten önce olamaz.");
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
