package com.peyzaj.peyzajtakipserver.enums;

import lombok.Getter;

import java.math.BigDecimal;

/**
 * Stok durumu. Veritabanında saklanmaz; her istekte güncel miktar ve kritik seviyeden hesaplanır.
 * <ul>
 *   <li>STOKTA_YOK : miktar &lt;= 0</li>
 *   <li>KRITIK     : 0 &lt; miktar &lt;= kritik seviye (min_stock_level)</li>
 *   <li>YETERLI    : miktar &gt; kritik seviye</li>
 * </ul>
 */
@Getter
public enum StockStatus {
    YETERLI("Yeterli"),
    KRITIK("Kritik"),
    STOKTA_YOK("Stokta yok");

    private final String label;

    StockStatus(String label) {
        this.label = label;
    }

    /** Uygulamadaki tek durum kuralı; stok ekranı, kritik stok listesi ve bildirimler bunu kullanır. */
    public static StockStatus of(BigDecimal quantity, Integer minStockLevel) {
        if (quantity == null || quantity.signum() <= 0) {
            return STOKTA_YOK;
        }
        int min = minStockLevel == null ? 0 : minStockLevel;
        return quantity.compareTo(BigDecimal.valueOf(min)) <= 0 ? KRITIK : YETERLI;
    }

    /** Uyarı gerektiren durum mu (KRITIK veya STOKTA_YOK). */
    public boolean isAlert() {
        return this != YETERLI;
    }
}
