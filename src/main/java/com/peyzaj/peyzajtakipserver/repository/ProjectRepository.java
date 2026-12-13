package com.peyzaj.peyzajtakipserver.repository;

import com.peyzaj.peyzajtakipserver.entity.ProjectEntity;
import com.peyzaj.peyzajtakipserver.enums.ProjectStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.time.LocalDateTime;


@Repository
public interface ProjectRepository extends JpaRepository<ProjectEntity, Long> {

    @EntityGraph(attributePaths = "assignedUser")
    Optional<ProjectEntity> findByIdAndIsDeletedFalse(Long id);

    @EntityGraph(attributePaths = "assignedUser")
    List<ProjectEntity> findAllByIsDeletedFalseOrderByScheduledDateTimeAsc();

    @EntityGraph(attributePaths = "assignedUser")
    List<ProjectEntity> findAllByStatusAndIsDeletedFalseOrderByScheduledDateTimeAsc(ProjectStatus status);

    @EntityGraph(attributePaths = "assignedUser")
    List<ProjectEntity> findAllByAssignedUser_IdAndIsDeletedFalseOrderByScheduledDateTimeAsc(Long assignedUserId);

    @EntityGraph(attributePaths = "assignedUser")
    List<ProjectEntity> findAllByScheduledDateTimeBetweenAndIsDeletedFalseOrderByScheduledDateTimeAsc(
            LocalDateTime start, LocalDateTime end);

    @EntityGraph(attributePaths = "assignedUser")
    List<ProjectEntity> findAllByScheduledDateTimeAfterAndStatusNotAndIsDeletedFalseOrderByScheduledDateTimeAsc(
            LocalDateTime dateTime, ProjectStatus status);

    long countByScheduledDateTimeBetweenAndStatusNotAndIsDeletedFalse(
            LocalDateTime start, LocalDateTime end, ProjectStatus status);

}
