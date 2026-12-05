package com.peyzaj.peyzajtakipserver.service.Impl;

import com.peyzaj.peyzajtakipserver.Dtos.NotificationDto;
import com.peyzaj.peyzajtakipserver.converter.NotificationConverter;
import com.peyzaj.peyzajtakipserver.entity.NotificationEntity;
import com.peyzaj.peyzajtakipserver.repository.NotificationRepository;
import com.peyzaj.peyzajtakipserver.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class NotificationServiceImpl implements NotificationService {

    private static final int TITLE_MAX_LENGTH = 150;
    private static final int MESSAGE_MAX_LENGTH = 1000;

    private final NotificationRepository notificationRepository;
    private final NotificationConverter notificationConverter;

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
