package com.peyzaj.peyzajtakipserver.entity;
import jakarta.persistence.*;
@Entity
@Table(name="product_type")

public class ProductTypeEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name="name",nullable= false, length=150)
    private String name;

    @Column(name="category_id",nullable= false)
    private Long categoryId;

    @Column(name="description", length=1000)
    private String description;

    @Column(name="unit_id",nullable= false)
    private Long unitId;

    @Column(name="image_url", length=500)
    private String imageUrl;

    @Column(name="min_stock_level",nullable= false)
    private Integer minStockLevel;

    @Column(name="is_active",nullable=false)
    private Boolean isActive=true;

    public ProductTypeEntity(){
    }

    public ProductTypeEntity(Long id,String name,String description,
                             Long categoryId,Long unitId,String imageUrl,
                             Integer minStockLevel,Boolean isActive){
        this.id=id;
        this.name=name;
        this.categoryId=categoryId;
        this.description=description;
        this.unitId=unitId;
        this.imageUrl=imageUrl;
        this.minStockLevel=minStockLevel;
        this.isActive=isActive;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Long categoryId) {
        this.categoryId = categoryId;
    }

    public Long getUnitId() {
        return unitId;
    }

    public void setUnitId(Long unitId) {
        this.unitId = unitId;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public Integer getMinStockLevel() {
        return minStockLevel;
    }

    public void setMinStockLevel(Integer minStockLevel) {
        this.minStockLevel = minStockLevel;
    }

    public Boolean getIsActive() {
        return isActive;
    }

    public void setIsActive(Boolean isActive) {
        this.isActive = isActive;
    }
}

