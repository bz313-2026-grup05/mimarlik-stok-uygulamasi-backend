package com.peyzaj.peyzajtakipserver.service;

import com.peyzaj.peyzajtakipserver.Dtos.NotificationDto;

import java.util.List;

public interface NotificationService {
    NotificationDto create(NotificationDto notificationDto);
    NotificationDto getById(Long id);
    List<NotificationDto> getAllByUserId(Long userId);
    List<NotificationDto> getUnreadByUserId(Long userId);
    long countUnreadByUserId(Long userId);
    NotificationDto markAsRead(Long id);
    void delete(Long id);
}
