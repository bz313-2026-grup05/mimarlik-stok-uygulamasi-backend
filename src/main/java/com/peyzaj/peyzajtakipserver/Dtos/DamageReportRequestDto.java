package com.peyzaj.peyzajtakipserver.Dtos;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
public class DamageReportRequestDto {
    @NotNull
    @Positive
    private Long productTypeId;

    @NotNull
    @Positive
    @Digits(integer = 15, fraction = 4)
    private BigDecimal quantity;

    @Size(max = 1000)
    private String description;
}
