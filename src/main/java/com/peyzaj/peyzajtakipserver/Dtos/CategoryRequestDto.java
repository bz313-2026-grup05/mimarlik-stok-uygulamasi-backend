package com.peyzaj.peyzajtakipserver.Dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CategoryRequestDto {

    @NotBlank(message = "Kategori adı boş olamaz.")
    @Size(max = 150, message = "Kategori adı en fazla 150 karakter olabilir.")
    private String name;

    @Size(max = 1000, message = "Açıklama en fazla 1000 karakter olabilir.")
    private String description;

    /** Boş bırakılırsa oluşturmada true, güncellemede mevcut değer korunur. */
    private Boolean isActive;
}
