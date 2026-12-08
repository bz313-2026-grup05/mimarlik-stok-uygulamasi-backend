package com.peyzaj.peyzajtakipserver.service.Impl;

import com.peyzaj.peyzajtakipserver.entity.NotificationEntity;
import com.peyzaj.peyzajtakipserver.entity.ProductTypeEntity;
import com.peyzaj.peyzajtakipserver.enums.NotificationType;
import com.peyzaj.peyzajtakipserver.enums.StockStatus;
import com.peyzaj.peyzajtakipserver.repository.CategoryTypeRepository;
import com.peyzaj.peyzajtakipserver.repository.StockNotificationRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Stok durumu değiştiğinde kritik stok bildirimi oluşturur. Stok işlemleriyle aynı transaction'da çalışır;
 * stok işlemi geri alınırsa bildirim de geri alınır.
 *
 * <p>Tekrar önleme kuralları:
 * <ul>
 *   <li>Yalnız durum kötüleştiğinde bildirim oluşur: YETERLI -> KRITIK/STOKTA_YOK veya KRITIK -> STOKTA_YOK.
 *       Kritik seviyedeyken miktar biraz daha azalırsa (3 -> 2) yeni bildirim oluşmaz.</li>
 *   <li>Kullanıcının aynı ürün ve aynı seviye için okunmamış bildirimi varsa ona tekrar bildirim gönderilmez.</li>
 *   <li>Pasif ürünler için bildirim oluşmaz.</li>
 * </ul>
 */
@Component
public class StockAlertNotifier {

    static final String TITLE_CRITICAL = "Kritik stok";
    static final String TITLE_OUT_OF_STOCK = "Stokta yok";

    private final StockNotificationRepository notificationRepository;
    private final CategoryTypeRepository categoryRepository;

    public StockAlertNotifier(StockNotificationRepository notificationRepository,
                              CategoryTypeRepository categoryRepository) {
        this.notificationRepository = notificationRepository;
        this.categoryRepository = categoryRepository;
    }

    /**
     * @param before işlem öncesi durum; yeni ürün veya önceden pasif ürün için null
     * @return oluşturulan bildirim sayısı
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public int onStockStatusChanged(ProductTypeEntity product, BigDecimal quantity,
                                    StockStatus before, StockStatus after) {
        if (!shouldNotify(product, before, after)) {
            return 0;
        }
        String title = after == StockStatus.STOKTA_YOK ? TITLE_OUT_OF_STOCK : TITLE_CRITICAL;

        Set<Long> recipients = new HashSet<>(notificationRepository.findAllUserIds());
        recipients.removeAll(notificationRepository.findUserIdsWithUnread(
                NotificationType.STOCK_LOW, product.getId(), title));
        if (recipients.isEmpty()) {
            return 0;
        }

        String message = buildMessage(product, quantity, after);
        List<NotificationEntity> notifications = recipients.stream().map(userId -> {
            NotificationEntity n = new NotificationEntity();
            n.setUserId(userId);
            n.setType(NotificationType.STOCK_LOW);
            n.setTitle(title);
            n.setMessage(message);
            n.setProductTypeId(product.getId());
            n.setIsRead(false);
            return n;
        }).toList();
        notificationRepository.saveAll(notifications);
        return notifications.size();
    }

    static boolean shouldNotify(ProductTypeEntity product, StockStatus before, StockStatus after) {
        if (after == null || !after.isAlert() || !Boolean.TRUE.equals(product.getIsActive())) {
            return false;
        }
        if (before == null || !before.isAlert()) {
            return true;
        }
        return before == StockStatus.KRITIK && after == StockStatus.STOKTA_YOK;
    }

    private String buildMessage(ProductTypeEntity product, BigDecimal quantity, StockStatus status) {
        String category = categoryRepository.findById(product.getCategoryId())
                .map(c -> " (" + c.getName() + ")").orElse("");
        String qty = quantity == null ? "0" : plain(quantity);
        String text = status == StockStatus.STOKTA_YOK
                ? product.getName() + category + " stokta kalmadı. Kritik seviye: " + product.getMinStockLevel() + "."
                : product.getName() + category + " kritik seviyede: " + qty + " / " + product.getMinStockLevel() + " kaldı.";
        return text.length() > 1000 ? text.substring(0, 1000) : text;
    }

    private static String plain(BigDecimal value) {
        BigDecimal stripped = value.stripTrailingZeros();
        return (stripped.scale() < 0 ? stripped.setScale(0) : stripped).toPlainString();
    }
}
