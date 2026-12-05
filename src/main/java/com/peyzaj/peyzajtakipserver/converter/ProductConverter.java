package com.peyzaj.peyzajtakipserver.converter;

import com.peyzaj.peyzajtakipserver.Dtos.ProductDto;
import com.peyzaj.peyzajtakipserver.entity.ProductCategoryEntity;
import com.peyzaj.peyzajtakipserver.entity.ProductEntity;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ProductConverter {

    public ProductDto toDto(ProductEntity product) {
        if (product == null) return null;
        ProductCategoryEntity category = product.getCategory();
        return ProductDto.builder()
                .id(product.getId())
                .name(product.getName())
                .description(product.getDescription())
                .categoryId(category == null ? null : category.getId())
                .categoryName(category == null ? null : category.getName())
                .unitId(product.getUnitId())
                .imageUrl(product.getImageUrl())
                .minStockLevel(product.getMinStockLevel())
                .isActive(product.getIsActive())
                .build();
    }

    public List<ProductDto> toDtoList(List<ProductEntity> products) {
        return products.stream().map(this::toDto).toList();
    }

    public ProductEntity toEntity(ProductDto dto, ProductCategoryEntity category) {
        ProductEntity product = new ProductEntity();
        updateEntity(product, dto, category);
        return product;
    }

    public void updateEntity(ProductEntity product, ProductDto dto, ProductCategoryEntity category) {
        product.setName(dto.getName().trim());
        product.setDescription(dto.getDescription());
        product.setCategory(category);
        product.setUnitId(dto.getUnitId());
        product.setImageUrl(dto.getImageUrl());
        product.setMinStockLevel(dto.getMinStockLevel() == null ? 0 : dto.getMinStockLevel());
        product.setIsActive(dto.getIsActive() == null ? Boolean.TRUE : dto.getIsActive());
    }
}
