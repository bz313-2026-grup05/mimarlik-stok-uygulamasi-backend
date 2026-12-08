package com.peyzaj.peyzajtakipserver.Dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** Aktif ürünler arasında kritik ve stokta olmayan ürün sayıları (ör. "Kritik ürünleri gör (8)"). */
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class CriticalStockSummaryDto {
    private long criticalCount;
    private long outOfStockCount;
    private long totalAlertCount;
}
