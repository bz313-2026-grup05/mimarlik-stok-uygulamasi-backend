package com.peyzaj.peyzajtakipserver.Dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@NoArgsConstructor
@AllArgsConstructor
@Builder
@Getter
@Setter
public class ProductCategoryDto {

    private Long id;

    private String name;

    private String description;

    // Gönderilmezse yeni kategori aktif olarak oluşturulur, güncellemede mevcut değer korunur
    private Boolean isActive;
}
