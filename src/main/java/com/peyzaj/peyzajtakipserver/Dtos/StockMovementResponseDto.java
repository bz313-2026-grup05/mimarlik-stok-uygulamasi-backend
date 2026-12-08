package com.peyzaj.peyzajtakipserver.Dtos;

import com.peyzaj.peyzajtakipserver.enums.StockMovementType;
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
public class StockMovementResponseDto {
    private Long id;
    private Long stockId;
    private StockMovementType movementType;
    private BigDecimal quantity;
    private BigDecimal unitPrice;
    private LocalDateTime movementDate;
    private String referenceNo;
    private String description;
    private Long insertUserId;
}
