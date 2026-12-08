package com.peyzaj.peyzajtakipserver.entity;

import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDateTime;

/**
 * Her kayıt eklenirken / güncellenirken BaseEntity'deki denetim (audit) alanlarını doldurur.
 * Bu alanlar veritabanında NOT NULL olduğu için doldurulmazsa save() hata verir.
 */
public class BaseEntityListener {

    // Giriş yapmış kullanıcı yoksa (ör. sistem işlemleri, henüz bitmemiş login akışı) kullanılacak id
    private static final Long SYSTEM_USER_ID = 0L;

    @PrePersist
    public void onPrePersist(BaseEntity baseEntity) {
        LocalDateTime now = LocalDateTime.now();
        Long userId = getCurrentUserId();

        baseEntity.setInsertDateTime(now);
        baseEntity.setInsertUserId(userId);
        baseEntity.setLastUpdateDateTime(now);
        baseEntity.setLastUpdateUserId(userId);

        if (baseEntity.getIsDeleted() == null) {
            baseEntity.setIsDeleted(false);
        }
    }

    @PreUpdate
    public void onPreUpdate(BaseEntity baseEntity) {
        baseEntity.setLastUpdateDateTime(LocalDateTime.now());
        baseEntity.setLastUpdateUserId(getCurrentUserId());
    }

    private Long getCurrentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null
                && authentication.isAuthenticated()
                && authentication.getPrincipal() instanceof User user
                && user.getId() != null) {
            return user.getId();
        }
        return SYSTEM_USER_ID;
    }
}
