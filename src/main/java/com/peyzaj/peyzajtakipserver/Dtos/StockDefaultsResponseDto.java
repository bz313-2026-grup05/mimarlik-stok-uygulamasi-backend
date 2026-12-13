package com.peyzaj.peyzajtakipserver.Dtos;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class StockDefaultsResponseDto {
    private Integer defaultMinStockLevel;
}
