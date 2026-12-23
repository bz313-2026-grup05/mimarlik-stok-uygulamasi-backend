package com.peyzaj.peyzajtakipserver.repository;

import com.peyzaj.peyzajtakipserver.entity.ProjectEntity;
import com.peyzaj.peyzajtakipserver.enums.ProjectStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface ProjectRepository extends JpaRepository<ProjectEntity, Long> {

    @EntityGraph(attributePaths = {"assignedUser", "product"})
    Optional<ProjectEntity> findByIdAndIsDeletedFalse(Long id);

    @EntityGraph(attributePaths = {"assignedUser", "product"})
    List<ProjectEntity> findAllByIsDeletedFalseOrderByScheduledDateTimeAsc();

    @EntityGraph(attributePaths = {"assignedUser", "product"})
    List<ProjectEntity> findAllByStatusAndIsDeletedFalseOrderByScheduledDateTimeAsc(ProjectStatus status);

    @EntityGraph(attributePaths = {"assignedUser", "product"})
    List<ProjectEntity> findAllByAssignedUser_IdAndIsDeletedFalseOrderByScheduledDateTimeAsc(Long assignedUserId);

    @EntityGraph(attributePaths = {"assignedUser", "product"})
    List<ProjectEntity> findAllByProduct_IdAndIsDeletedFalseOrderByScheduledDateTimeAsc(Long productId);

    @EntityGraph(attributePaths = {"assignedUser", "product"})
    List<ProjectEntity> findAllByScheduledDateTimeBetweenAndIsDeletedFalseOrderByScheduledDateTimeAsc(
            LocalDateTime start, LocalDateTime end);

    @EntityGraph(attributePaths = {"assignedUser", "product"})
    List<ProjectEntity> findAllByScheduledDateTimeAfterAndStatusNotAndIsDeletedFalseOrderByScheduledDateTimeAsc(
            LocalDateTime dateTime, ProjectStatus status);

    @EntityGraph(attributePaths = {"assignedUser", "product"})
    List<ProjectEntity> findAllByScheduledDateTimeBeforeAndStatusNotAndOverdueNotifiedAtIsNullAndIsDeletedFalse(
            LocalDateTime dateTime, ProjectStatus status);

    /** Durum değişikliklerini sıraya koyar; eşzamanlı iki "tamamla" iki sonraki bakım oluşturmaz. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from ProjectEntity p where p.id = :id and p.isDeleted = false")
    Optional<ProjectEntity> findByIdForUpdate(@Param("id") Long id);

    boolean existsByIdAndIsDeletedFalse(Long id);

    boolean existsByParentProjectIdAndScheduledDateTimeAndIsDeletedFalse(Long parentId, LocalDateTime scheduled);

    long countByAssignedUser_IdAndStatusNotAndIsDeletedFalse(Long userId, ProjectStatus status);

    long countByScheduledDateTimeBetweenAndStatusNotAndIsDeletedFalse(
            LocalDateTime start, LocalDateTime end, ProjectStatus status);
}
