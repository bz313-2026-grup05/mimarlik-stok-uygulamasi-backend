package com.peyzaj.peyzajtakipserver.Dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CategoryResponseDto {
    private Long id;
    private String name;
    private String description;
    private Boolean isActive;
    /** Kategoriye bağlı (silinmemiş) stok sayısı. */
    private long stockCount;
    private LocalDateTime insertDateTime;
    private LocalDateTime lastUpdateDateTime;
}
