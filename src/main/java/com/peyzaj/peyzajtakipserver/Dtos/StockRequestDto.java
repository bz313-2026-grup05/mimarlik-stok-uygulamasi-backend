package com.peyzaj.peyzajtakipserver.Dtos;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/** Stok (ürün) ekleme / güncelleme isteği. "Ürün ekle" formundaki alanları karşılar. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class StockRequestDto {

    @NotBlank(message = "Ürün adı boş olamaz.")
    @Size(max = 150, message = "Ürün adı en fazla 150 karakter olabilir.")
    private String name;

    @Size(max = 1000, message = "Açıklama en fazla 1000 karakter olabilir.")
    private String description;

    @NotNull(message = "Kategori seçilmelidir.")
    @Positive(message = "Kategori id pozitif olmalıdır.")
    private Long categoryId;

    /** Birim id. Boş bırakılırsa yapılandırmadaki varsayılan birim kullanılır (stock.default-unit-id). */
    @Positive(message = "Birim id pozitif olmalıdır.")
    private Long unitId;

    @Size(max = 500, message = "Görsel adresi en fazla 500 karakter olabilir.")
    private String imageUrl;

    /** Kritik seviye. Boş bırakılırsa oluşturmada varsayılan (stock.default-critical-level), güncellemede mevcut değer kullanılır. */
    @PositiveOrZero(message = "Kritik seviye negatif olamaz.")
    private Integer minStockLevel;

    /**
     * Stok miktarı. Oluşturmada başlangıç miktarıdır (IN hareketi olarak kaydedilir).
     * Güncellemede hedef miktardır; farkı ADJUSTMENT hareketi olarak kaydedilir. Boş bırakılırsa miktar değişmez.
     */
    @PositiveOrZero(message = "Stok miktarı negatif olamaz.")
    @Digits(integer = 15, fraction = 4, message = "Stok miktarı en fazla 15 tam ve 4 ondalık basamak içerebilir.")
    private BigDecimal quantity;

    private Boolean isActive;

    /** Kullanıcının ekranda gördüğü miktar (opsiyonel). Sunucudaki miktar farklıysa işlem 409 ile reddedilir. */
    private BigDecimal expectedQuantity;
}
