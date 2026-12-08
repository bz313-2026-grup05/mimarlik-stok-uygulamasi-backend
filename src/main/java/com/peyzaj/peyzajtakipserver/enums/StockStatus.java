package com.peyzaj.peyzajtakipserver.enums;

import lombok.Getter;

/**
 * Stok durumu. Veritabanında saklanmaz; miktar ve kritik seviyeden hesaplanır.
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
}
