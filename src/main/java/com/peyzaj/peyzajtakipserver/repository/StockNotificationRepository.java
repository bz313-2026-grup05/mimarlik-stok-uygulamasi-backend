package com.peyzaj.peyzajtakipserver.repository;

import com.peyzaj.peyzajtakipserver.entity.NotificationEntity;
import com.peyzaj.peyzajtakipserver.enums.NotificationType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/**
 * Kritik stok bildirimleri için mevcut "notifications" tablosu (type = STOCK_LOW) kullanılır.
 * Okundu bilgisi is_read / read_date_time, ürün bağlantısı product_type_id kolonlarında tutulur; yeni kolon yoktur.
 */
public interface StockNotificationRepository extends JpaRepository<NotificationEntity, Long> {

    @Query("select n from NotificationEntity n where n.userId = :userId and n.type = :type and n.isDeleted = false")
    List<NotificationEntity> findByUser(@Param("userId") Long userId, @Param("type") NotificationType type);

    @Query("select n from NotificationEntity n where n.id = :id and n.userId = :userId " +
            "and n.type = :type and n.isDeleted = false")
    Optional<NotificationEntity> findOwned(@Param("id") Long id, @Param("userId") Long userId,
                                           @Param("type") NotificationType type);

    /** Okunmamış, ürünü silinmemiş bildirim sayısı (ekrandaki "Bildirim (2)" rozeti). */
    @Query("select count(n) from NotificationEntity n where n.userId = :userId and n.type = :type " +
            "and n.isRead = false and n.isDeleted = false and exists (select p.id from ProductTypeEntity p " +
            "where p.id = n.productTypeId and p.isDeleted = false)")
    long countUnread(@Param("userId") Long userId, @Param("type") NotificationType type);

    /** Tekrar önleme: aynı ürün ve aynı seviye (başlık) için hâlâ okunmamış bildirimi olan kullanıcılar. */
    @Query("select distinct n.userId from NotificationEntity n where n.type = :type and n.productTypeId = :productId " +
            "and n.title = :title and n.isRead = false and n.isDeleted = false")
    List<Long> findUserIdsWithUnread(@Param("type") NotificationType type, @Param("productId") Long productId,
                                     @Param("title") String title);

    /** Bildirim alıcıları: mevcut users tablosundaki tüm kullanıcılar (salt okuma). */
    @Query("select u.id from User u")
    List<Long> findAllUserIds();
}
