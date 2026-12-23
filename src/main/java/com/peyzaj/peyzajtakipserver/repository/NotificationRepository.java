package com.peyzaj.peyzajtakipserver.repository;

import com.peyzaj.peyzajtakipserver.entity.NotificationEntity;
import com.peyzaj.peyzajtakipserver.enums.NotificationType;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface NotificationRepository extends JpaRepository<NotificationEntity, Long> {

    Optional<NotificationEntity> findByIdAndIsDeletedFalse(Long id);

    List<NotificationEntity> findAllByUserIdAndIsDeletedFalseOrderByInsertDateTimeDesc(Long userId);

    List<NotificationEntity> findAllByUserIdAndIsReadFalseAndIsDeletedFalseOrderByInsertDateTimeDesc(Long userId);

    long countByUserIdAndIsReadFalseAndIsDeletedFalse(Long userId);

    /** Kritik stok bildirimleri (STOCK_LOW) hariç: görev/bakım atama gibi genel bildirimler. */
    List<NotificationEntity> findAllByUserIdAndTypeNotAndIsDeletedFalseOrderByInsertDateTimeDesc(
            Long userId, NotificationType type, Limit limit);

    List<NotificationEntity> findAllByUserIdAndTypeNotAndIsReadFalseAndIsDeletedFalseOrderByInsertDateTimeDesc(
            Long userId, NotificationType type);

    /** Eski okunmuş bildirimleri siler; her kullanıcının son 5 bildirimi yaşına bakılmadan kalır. */
    @Modifying
    @Query(nativeQuery = true, value = """
            DELETE FROM notifications n
            WHERE n.is_read AND n.insert_date_time < :before
              AND n.id NOT IN (SELECT r.id FROM (
                    SELECT id, row_number() OVER (PARTITION BY user_id ORDER BY insert_date_time DESC, id DESC) AS sira
                    FROM notifications WHERE is_deleted = false) r WHERE r.sira <= 5)
            """)
    int deleteReadBefore(@Param("before") LocalDateTime before);

    List<NotificationEntity> findAllByIdInAndUserIdAndIsDeletedFalse(List<Long> ids, Long userId);
}
