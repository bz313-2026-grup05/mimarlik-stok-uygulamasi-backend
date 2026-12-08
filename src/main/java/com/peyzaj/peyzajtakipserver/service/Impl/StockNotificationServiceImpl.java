package com.peyzaj.peyzajtakipserver.service.Impl;

import com.peyzaj.peyzajtakipserver.Dtos.StockNotificationResponseDto;
import com.peyzaj.peyzajtakipserver.Dtos.StockResponseDto;
import com.peyzaj.peyzajtakipserver.entity.NotificationEntity;
import com.peyzaj.peyzajtakipserver.enums.NotificationType;
import com.peyzaj.peyzajtakipserver.exception.BadRequestException;
import com.peyzaj.peyzajtakipserver.exception.ResourceNotFoundException;
import com.peyzaj.peyzajtakipserver.repository.StockNotificationRepository;
import com.peyzaj.peyzajtakipserver.service.StockNotificationService;
import com.peyzaj.peyzajtakipserver.service.StockService;
import com.peyzaj.peyzajtakipserver.util.CurrentUser;
import com.peyzaj.peyzajtakipserver.util.TextSearchUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Bildirim kayıtları notifications tablosundan okunur; ürün adı, kategori, güncel miktar ve durum
 * her istekte StockService üzerinden hesaplanır. Ürünü silinmiş bildirimler listelenmez ve sayılmaz.
 */
@Service
@Transactional(readOnly = true)
public class StockNotificationServiceImpl implements StockNotificationService {

    private static final NotificationType TYPE = NotificationType.STOCK_LOW;

    private final StockNotificationRepository notificationRepository;
    private final StockService stockService;

    public StockNotificationServiceImpl(StockNotificationRepository notificationRepository, StockService stockService) {
        this.notificationRepository = notificationRepository;
        this.stockService = stockService;
    }

    @Override
    public List<StockNotificationResponseDto> list(Boolean unreadOnly, Long categoryId, String name, String sort) {
        boolean ascending = parseSort(sort);
        Long userId = CurrentUser.requireId();

        List<NotificationEntity> notifications = notificationRepository.findByUser(userId, TYPE).stream()
                .filter(n -> !Boolean.TRUE.equals(unreadOnly) || !Boolean.TRUE.equals(n.getIsRead()))
                .toList();
        Map<Long, StockResponseDto> stocks = stockService.findByIds(
                notifications.stream().map(NotificationEntity::getProductTypeId).filter(Objects::nonNull)
                        .distinct().toList());

        Comparator<NotificationEntity> byDate = Comparator
                .comparing(NotificationEntity::getInsertDateTime, Comparator.nullsFirst(Comparator.naturalOrder()))
                .thenComparing(NotificationEntity::getId, Comparator.nullsFirst(Comparator.naturalOrder()));

        return notifications.stream()
                .filter(n -> stocks.containsKey(n.getProductTypeId()))
                .filter(n -> categoryId == null || categoryId.equals(stocks.get(n.getProductTypeId()).getCategoryId()))
                .filter(n -> TextSearchUtil.containsIgnoringTurkish(stocks.get(n.getProductTypeId()).getName(), name))
                .sorted(ascending ? byDate : byDate.reversed())
                .map(n -> toDto(n, stocks.get(n.getProductTypeId())))
                .toList();
    }

    @Override
    public StockNotificationResponseDto getById(Long id) {
        NotificationEntity n = findOwned(id);
        return toDto(n, findStock(n));
    }

    @Override
    @Transactional
    public StockNotificationResponseDto markAsRead(Long id) {
        NotificationEntity n = findOwned(id);
        StockResponseDto stock = findStock(n);
        if (!Boolean.TRUE.equals(n.getIsRead())) {
            n.setIsRead(true);
            n.setReadDateTime(LocalDateTime.now());
            notificationRepository.save(n);
        }
        return toDto(n, stock);
    }

    @Override
    @Transactional
    public StockNotificationResponseDto markAsUnread(Long id) {
        NotificationEntity n = findOwned(id);
        StockResponseDto stock = findStock(n);
        if (Boolean.TRUE.equals(n.getIsRead())) {
            n.setIsRead(false);
            n.setReadDateTime(null);
            notificationRepository.save(n);
        }
        return toDto(n, stock);
    }

    @Override
    @Transactional
    public int markAllAsRead() {
        Long userId = CurrentUser.requireId();
        LocalDateTime now = LocalDateTime.now();
        List<NotificationEntity> unread = notificationRepository.findByUser(userId, TYPE).stream()
                .filter(n -> !Boolean.TRUE.equals(n.getIsRead()))
                .toList();
        unread.forEach(n -> {
            n.setIsRead(true);
            n.setReadDateTime(now);
        });
        notificationRepository.saveAll(unread);
        return unread.size();
    }

    @Override
    public long countUnread() {
        return notificationRepository.countUnread(CurrentUser.requireId(), TYPE);
    }

    // ---------------------------------------------------------------- yardımcılar

    /** Başka kullanıcının bildirimi de "bulunamadı" (404) döner; varlığı sızdırılmaz. */
    private NotificationEntity findOwned(Long id) {
        return notificationRepository.findOwned(id, CurrentUser.requireId(), TYPE)
                .orElseThrow(() -> notFound(id));
    }

    private StockResponseDto findStock(NotificationEntity n) {
        StockResponseDto stock = n.getProductTypeId() == null ? null
                : stockService.findByIds(List.of(n.getProductTypeId())).get(n.getProductTypeId());
        if (stock == null) {
            throw notFound(n.getId());
        }
        return stock;
    }

    private static ResourceNotFoundException notFound(Long id) {
        return new ResourceNotFoundException("Bildirim bulunamadı. id=" + id);
    }

    static boolean parseSort(String sort) {
        if (sort == null || sort.isBlank() || sort.equalsIgnoreCase("desc")) {
            return false;
        }
        if (sort.equalsIgnoreCase("asc")) {
            return true;
        }
        throw new BadRequestException("Geçersiz sort değeri: '" + sort + "'. 'asc' veya 'desc' olmalıdır.");
    }

    private static StockNotificationResponseDto toDto(NotificationEntity n, StockResponseDto stock) {
        boolean resolved = !stock.getStatus().isAlert() || !Boolean.TRUE.equals(stock.getIsActive());
        return StockNotificationResponseDto.builder()
                .id(n.getId())
                .title(n.getTitle())
                .message(n.getMessage())
                .isRead(n.getIsRead())
                .readDateTime(n.getReadDateTime())
                .createdAt(n.getInsertDateTime())
                .productId(stock.getId())
                .productName(stock.getName())
                .categoryId(stock.getCategoryId())
                .categoryName(stock.getCategoryName())
                .currentQuantity(stock.getQuantity())
                .minStockLevel(stock.getMinStockLevel())
                .currentStatus(stock.getStatus())
                .currentStatusLabel(stock.getStatus().getLabel())
                .resolved(resolved)
                .build();
    }
}
