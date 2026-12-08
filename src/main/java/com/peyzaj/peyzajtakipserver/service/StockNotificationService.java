package com.peyzaj.peyzajtakipserver.service;

import com.peyzaj.peyzajtakipserver.Dtos.StockNotificationResponseDto;

import java.util.List;

/** Oturum açmış kullanıcının kritik stok bildirimleri. */
public interface StockNotificationService {

    /**
     * @param unreadOnly true ise yalnız okunmamışlar
     * @param categoryId ürünün kategorisine göre filtre (opsiyonel)
     * @param name       ürün adına göre arama, Türkçe karakter duyarsız (opsiyonel)
     * @param sort       "desc" (varsayılan, en yeni önce) veya "asc"
     */
    List<StockNotificationResponseDto> list(Boolean unreadOnly, Long categoryId, String name, String sort);

    StockNotificationResponseDto getById(Long id);

    StockNotificationResponseDto markAsRead(Long id);

    StockNotificationResponseDto markAsUnread(Long id);

    /** @return okundu yapılan bildirim sayısı */
    int markAllAsRead();

    long countUnread();
}
