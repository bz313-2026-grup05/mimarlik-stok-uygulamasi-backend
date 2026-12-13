package com.peyzaj.peyzajtakipserver.Dtos;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class StockDefaultsUpdateDto {
    @NotNull(message = "Varsayılan kritik seviye zorunludur.")
    @PositiveOrZero(message = "Varsayılan kritik seviye negatif olamaz.")
    private Integer defaultMinStockLevel;
}
