package com.peyzaj.peyzajtakipserver.Dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DashboardSummaryDto {
    private long activeProductCount;
    private long criticalStockCount;
    // Bu projede bakım ve rezervasyon kayıtları tutulmadığından null döner.
    private Long todayTreatmentCount;
    private BigDecimal reservedProductQuantity;
    // Mevcut ürün modelinde/dashboard hesabında finansal toplam bulunmuyor.
    private BigDecimal inventoryValue;
}
