package com.peyzaj.peyzajtakipserver.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Ürün kategorisi (ör. Bitki, Taş, Sulama Malzemesi).
 * Uygulama içinden yeni kategori eklenebilir; ürünler (ProductEntity) bir kategoriye bağlanır.
 */
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@Entity
@Table(name = "category_types")
public class ProductCategoryEntity extends BaseEntity {

    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Column(name = "description", length = 1000)
    private String description;

    @Column(name = "is_active", nullable = false)
    private Boolean isActive = true;
}
