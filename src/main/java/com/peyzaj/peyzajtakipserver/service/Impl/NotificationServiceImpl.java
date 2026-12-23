package com.peyzaj.peyzajtakipserver.service.Impl;

import com.peyzaj.peyzajtakipserver.Dtos.NotificationDto;
import com.peyzaj.peyzajtakipserver.converter.NotificationConverter;
import com.peyzaj.peyzajtakipserver.entity.NotificationEntity;
import com.peyzaj.peyzajtakipserver.enums.NotificationType;
import com.peyzaj.peyzajtakipserver.repository.NotificationRepository;
import com.peyzaj.peyzajtakipserver.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Limit;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class NotificationServiceImpl implements NotificationService {

    private static final int TITLE_MAX_LENGTH = 150;
    private static final int MESSAGE_MAX_LENGTH = 4000;

    private final NotificationRepository notificationRepository;
    private final NotificationConverter notificationConverter;

    @Value("${app.notification-retention-days}")
    private int retentionDays;

    @Override
    @Transactional
    public NotificationDto create(NotificationDto dto) {
        validate(dto);
        NotificationEntity entity = notificationConverter.toEntity(dto);
        return notificationConverter.toDto(notificationRepository.save(entity));
    }

    @Override
    public NotificationDto getById(Long id) {
        return notificationConverter.toDto(findNotification(id));
    }

    @Override
    public List<NotificationDto> getAllByUserId(Long userId) {
        requireUserId(userId);
        return notificationConverter.toDtoList(
                notificationRepository.findAllByUserIdAndIsDeletedFalseOrderByInsertDateTimeDesc(userId));
    }

    @Override
    public List<NotificationDto> getUnreadByUserId(Long userId) {
        requireUserId(userId);
        return notificationConverter.toDtoList(
                notificationRepository.findAllByUserIdAndIsReadFalseAndIsDeletedFalseOrderByInsertDateTimeDesc(userId));
    }

    @Override
    public long countUnreadByUserId(Long userId) {
        requireUserId(userId);
        return notificationRepository.countByUserIdAndIsReadFalseAndIsDeletedFalse(userId);
    }

    @Override
    @Transactional
    public NotificationDto markAsRead(Long id) {
        NotificationEntity entity = findNotification(id);
        if (!Boolean.TRUE.equals(entity.getIsRead())) {
            entity.setIsRead(true);
            entity.setReadDateTime(LocalDateTime.now());
        }
        return notificationConverter.toDto(entity);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        findNotification(id).setIsDeleted(true);
    }

    @Override
    public List<NotificationDto> getGeneralByUserId(Long userId, Integer limit) {
        requireUserId(userId);
        List<NotificationEntity> latest = notificationRepository
                .findAllByUserIdAndTypeNotAndIsDeletedFalseOrderByInsertDateTimeDesc(
                        userId, NotificationType.STOCK_LOW, limit == null ? Limit.unlimited() : Limit.of(limit));
        if (limit == null) {
            return notificationConverter.toDtoList(latest);
        }
        // Sınır uygulansa da okunmamışların tamamı döner
        Map<Long, NotificationEntity> result = new LinkedHashMap<>();
        latest.forEach(n -> result.put(n.getId(), n));
        notificationRepository.findAllByUserIdAndTypeNotAndIsReadFalseAndIsDeletedFalseOrderByInsertDateTimeDesc(
                userId, NotificationType.STOCK_LOW).forEach(n -> result.putIfAbsent(n.getId(), n));
        return notificationConverter.toDtoList(List.copyOf(result.values()));
    }

    @Scheduled(initialDelay = 120_000, fixedDelay = 86_400_000)
    @Transactional
    public void deleteOldNotifications() {
        notificationRepository.deleteReadBefore(LocalDateTime.now().minusDays(retentionDays));
    }

    @Override
    @Transactional
    public void markOwnedAsRead(List<Long> ids, Long userId) {
        requireUserId(userId);
        notificationRepository.findAllByIdInAndUserIdAndIsDeletedFalse(ids, userId)
                .stream()
                .filter(n -> !Boolean.TRUE.equals(n.getIsRead()))
                .forEach(n -> {
                    n.setIsRead(true);
                    n.setReadDateTime(LocalDateTime.now());
                });
    }

    // ---------- yardımcı metotlar ----------

    private NotificationEntity findNotification(Long id) {
        if (id == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Bildirim id zorunludur.");
        }
        return notificationRepository.findByIdAndIsDeletedFalse(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Bildirim bulunamadı. id: " + id));
    }

    private void requireUserId(Long userId) {
        if (userId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Kullanıcı id (userId) zorunludur.");
        }
    }

    private void validate(NotificationDto dto) {
        if (dto == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Bildirim bilgileri boş olamaz.");
        }
        requireUserId(dto.getUserId());
        if (dto.getTitle() == null || dto.getTitle().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Bildirim başlığı zorunludur.");
        }
        if (dto.getTitle().length() > TITLE_MAX_LENGTH) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Başlık en fazla " + TITLE_MAX_LENGTH + " karakter olabilir.");
        }
        if (dto.getMessage() == null || dto.getMessage().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Bildirim mesajı zorunludur.");
        }
        if (dto.getMessage().length() > MESSAGE_MAX_LENGTH) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Mesaj en fazla " + MESSAGE_MAX_LENGTH + " karakter olabilir.");
        }
        if (dto.getType() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Bildirim tipi (type) zorunludur.");
        }
    }
}
