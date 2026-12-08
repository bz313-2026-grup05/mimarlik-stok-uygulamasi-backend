package com.peyzaj.peyzajtakipserver.entity;

import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * BaseEntity'deki zorunlu (nullable = false) denetim alanlarını doldurur.
 * Oturum açmış kullanıcı yoksa (ör. sistem işlemleri) SYSTEM_USER_ID yazılır.
 */
@Component
public class BaseEntityListener {

    public static final Long SYSTEM_USER_ID = 0L;

    @PrePersist
    public void onPrePersist(BaseEntity baseEntity){
        LocalDateTime now = LocalDateTime.now();
        Long userId = currentUserId();
        if (baseEntity.getInsertDateTime() == null) {
            baseEntity.setInsertDateTime(now);
        }
        if (baseEntity.getInsertUserId() == null) {
            baseEntity.setInsertUserId(userId);
        }
        baseEntity.setLastUpdateDateTime(now);
        baseEntity.setLastUpdateUserId(userId);
        if (baseEntity.getIsDeleted() == null) {
            baseEntity.setIsDeleted(false);
        }
    }

    @PreUpdate
    public void onPreUpdate(BaseEntity baseEntity){
        baseEntity.setLastUpdateDateTime(LocalDateTime.now());
        baseEntity.setLastUpdateUserId(currentUserId());
    }

    private static Long currentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof User user && user.getId() != null) {
            return user.getId();
        }
        return SYSTEM_USER_ID;
    }
}
