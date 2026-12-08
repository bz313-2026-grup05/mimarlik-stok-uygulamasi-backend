package com.peyzaj.peyzajtakipserver.Dtos;

import com.peyzaj.peyzajtakipserver.enums.StockStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StockResponseDto {
    private Long id;
    private String name;
    private String description;
    private Long categoryId;
    private String categoryName;
    private Long unitId;
    private String imageUrl;
    /** Stok hareketlerinden hesaplanan güncel miktar. */
    private BigDecimal quantity;
    private Integer minStockLevel;
    private StockStatus status;
    private String statusLabel;
    private Boolean isActive;
    private LocalDateTime insertDateTime;
    private LocalDateTime lastUpdateDateTime;
}
