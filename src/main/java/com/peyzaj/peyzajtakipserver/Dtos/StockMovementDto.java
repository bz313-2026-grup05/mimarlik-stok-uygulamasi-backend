package com.peyzaj.peyzajtakipserver.Dtos;

import com.peyzaj.peyzajtakipserver.enums.StockMovementType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@NoArgsConstructor
@AllArgsConstructor
@Builder
@Getter
@Setter
public class StockMovementDto {

    private Long id;

    // İstekte gönderilir: hareketin ait olduğu ürün tipi
    private Long productTypeId;

    // Sadece cevapta doldurulur (ekranda göstermek için)
    private String productTypeName;

    private StockMovementType movementType;

    private BigDecimal quantity;

    private BigDecimal unitPrice;

    private LocalDateTime movementDate;

    private String referenceNo;

    private String description;
}
