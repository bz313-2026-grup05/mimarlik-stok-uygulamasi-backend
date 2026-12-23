package com.peyzaj.peyzajtakipserver.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** Uygulama genelindeki ayarlar; tek satır olarak tutulur. */
@Entity
@Table(name = "app_settings")
@Getter
@Setter
@NoArgsConstructor
public class AppSettingsEntity extends BaseEntity {

    @Column(name = "default_min_stock_level", nullable = false)
    private Integer defaultMinStockLevel = 10;

    /** Son gün sonu stok raporunun kapsadığı sürenin bitişi. */
    @Column(name = "last_stock_report_at")
    private LocalDateTime lastStockReportAt;
}
