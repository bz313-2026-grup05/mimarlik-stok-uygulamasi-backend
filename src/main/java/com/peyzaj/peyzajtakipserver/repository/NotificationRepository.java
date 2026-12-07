package com.peyzaj.peyzajtakipserver.repository;

import com.peyzaj.peyzajtakipserver.entity.NotificationEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface NotificationRepository extends JpaRepository<NotificationEntity, Long> {

    Optional<NotificationEntity> findByIdAndIsDeletedFalse(Long id);

    List<NotificationEntity> findAllByUserIdAndIsDeletedFalseOrderByInsertDateTimeDesc(Long userId);

    List<NotificationEntity> findAllByUserIdAndIsReadFalseAndIsDeletedFalseOrderByInsertDateTimeDesc(Long userId);

    long countByUserIdAndIsReadFalseAndIsDeletedFalse(Long userId);
}
