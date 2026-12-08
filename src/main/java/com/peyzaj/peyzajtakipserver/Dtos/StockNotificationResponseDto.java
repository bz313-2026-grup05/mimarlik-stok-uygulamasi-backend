package com.peyzaj.peyzajtakipserver.Dtos;

import com.peyzaj.peyzajtakipserver.enums.StockStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Kritik stok bildirimi. title/message bildirim anındaki durumu anlatır; current* alanları ve resolved
 * ise ürünün şu anki durumunu yansıtır (stok yenilendiyse resolved = true).
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StockNotificationResponseDto {
    private Long id;
    private String title;
    private String message;
    private Boolean isRead;
    private LocalDateTime readDateTime;
    private LocalDateTime createdAt;

    private Long productId;
    private String productName;
    private Long categoryId;
    private String categoryName;
    private BigDecimal currentQuantity;
    private Integer minStockLevel;
    private StockStatus currentStatus;
    private String currentStatusLabel;
    /** Ürün artık kritik/tükenmiş değilse veya pasife alındıysa true. */
    private boolean resolved;
}
