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


    /** Görev/bakım ataması gibi genel bildirimler; kritik stok bildirimleri hariç. */
    List<NotificationDto> getGeneralByUserId(Long userId, Integer limit);

    /** Kullanıcının kendi bildirimlerini tipinden bağımsız okundu yapar; başkasına ait id'ler yok sayılır. */
    void markOwnedAsRead(List<Long> ids, Long userId);
}
