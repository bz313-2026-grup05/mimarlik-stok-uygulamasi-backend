package com.peyzaj.peyzajtakipserver.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Ürün (ör. Mavi Ladin, Dekoratif Çakıl). Her ürün bir kategoriye (ProductCategoryEntity) aittir;
 * stok hareketleri (StockMovementEntity) bu ürüne bağlanır.
 */
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@Entity
@Table(name = "product_types")
public class ProductEntity extends BaseEntity {

    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Column(name = "description", length = 1000)
    private String description;

    // Ürünün ait olduğu kategori. Yeni ürün mevcut bir kategoriye bağlanarak eklenir.
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private ProductCategoryEntity category;

    @Column(name = "unit_id", nullable = false)
    private Long unitId;

    @Column(name = "image_url", length = 500)
    private String imageUrl;

    @Column(name = "min_stock_level", nullable = false)
    private Integer minStockLevel = 0;

    @Column(name = "is_active", nullable = false)
    private Boolean isActive = true;
}
