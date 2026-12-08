package com.peyzaj.peyzajtakipserver.repository;

import com.peyzaj.peyzajtakipserver.entity.ProjectEntity;
import com.peyzaj.peyzajtakipserver.enums.ProjectStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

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
}
