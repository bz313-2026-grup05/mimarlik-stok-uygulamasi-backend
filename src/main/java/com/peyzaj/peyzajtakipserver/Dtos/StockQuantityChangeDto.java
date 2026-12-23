package com.peyzaj.peyzajtakipserver.Dtos;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * Stoklar ekranındaki "+" / "-" butonları için miktar değişikliği.
 * Pozitif miktar stok girişi (IN), negatif miktar stok çıkışı (OUT) olarak kaydedilir.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class StockQuantityChangeDto {

    @NotNull(message = "Miktar (amount) zorunludur.")
    @Digits(integer = 15, fraction = 4, message = "Miktar en fazla 15 tam ve 4 ondalık basamak içerebilir.")
    private BigDecimal amount;

    @Size(max = 100, message = "Referans no en fazla 100 karakter olabilir.")
    private String referenceNo;

    @Size(max = 1000, message = "Açıklama en fazla 1000 karakter olabilir.")
    private String description;

    /** Kullanıcının ekranda gördüğü miktar (opsiyonel). Sunucudaki miktar farklıysa işlem 409 ile reddedilir. */
    private BigDecimal expectedQuantity;
}
