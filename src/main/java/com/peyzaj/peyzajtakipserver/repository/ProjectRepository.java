package com.peyzaj.peyzajtakipserver.repository;

import com.peyzaj.peyzajtakipserver.entity.ProjectEntity;
import com.peyzaj.peyzajtakipserver.enums.ProjectStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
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
    List<ProjectEntity> findAllByScheduledDateTimeBeforeAndStatusNotAndIsDeletedFalse(
            LocalDateTime dateTime, ProjectStatus status);

    long countByScheduledDateTimeBetweenAndStatusNotAndIsDeletedFalse(
            LocalDateTime start, LocalDateTime end, ProjectStatus status);
}
