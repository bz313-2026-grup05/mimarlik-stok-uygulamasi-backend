package com.peyzaj.peyzajtakipserver.converter;

import com.peyzaj.peyzajtakipserver.Dtos.ProductCategoryDto;
import com.peyzaj.peyzajtakipserver.entity.ProductCategoryEntity;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * ProductCategoryEntity <-> ProductCategoryDto dönüşümlerini yapar.
 */
@Component
public class ProductCategoryConverter {

    public ProductCategoryDto toDto(ProductCategoryEntity entity) {
        if (entity == null) {
            return null;
        }

        return ProductCategoryDto.builder()
                .id(entity.getId())
                .name(entity.getName())
                .description(entity.getDescription())
                .isActive(entity.getIsActive())
                .build();
    }

    public List<ProductCategoryDto> toDtoList(List<ProductCategoryEntity> entities) {
        return entities.stream()
                .map(this::toDto)
                .toList();
    }

    // Yeni kayıt için: DTO -> yeni Entity
    public ProductCategoryEntity toEntity(ProductCategoryDto dto) {
        ProductCategoryEntity entity = new ProductCategoryEntity();
        updateEntity(entity, dto);
        return entity;
    }

    // Güncelleme için: mevcut Entity'nin alanlarını DTO'dan gelen değerlerle değiştirir.
    // id ve BaseEntity alanlarına (insert/update bilgileri, isDeleted) dokunmaz.
    // isActive gönderilmemişse mevcut değer korunur.
    public void updateEntity(ProductCategoryEntity entity, ProductCategoryDto dto) {
        entity.setName(dto.getName() != null ? dto.getName().trim() : null);
        entity.setDescription(dto.getDescription());
        if (dto.getIsActive() != null) {
            entity.setIsActive(dto.getIsActive());
        }
    }
}
