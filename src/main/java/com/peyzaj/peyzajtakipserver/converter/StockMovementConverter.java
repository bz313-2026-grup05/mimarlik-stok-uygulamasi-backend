package com.peyzaj.peyzajtakipserver.converter;

import com.peyzaj.peyzajtakipserver.Dtos.StockMovementDto;
import com.peyzaj.peyzajtakipserver.entity.ProductTypeEntity;
import com.peyzaj.peyzajtakipserver.entity.StockMovementEntity;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * StockMovementEntity <-> StockMovementDto dönüşümlerini yapar.
 * productType ilişkisi (ManyToOne) olduğu için alanlar elle eşleniyor;
 * ProductTypeEntity'yi bulmak service katmanının işidir, converter sadece dönüştürür.
 */
@Component
public class StockMovementConverter {

    public StockMovementDto toDto(StockMovementEntity entity) {
        if (entity == null) {
            return null;
        }

        ProductTypeEntity productType = entity.getProductType();

        return StockMovementDto.builder()
                .id(entity.getId())
                .productTypeId(productType != null ? productType.getId() : null)
                .productTypeName(productType != null ? productType.getName() : null)
                .movementType(entity.getMovementType())
                .quantity(entity.getQuantity())
                .unitPrice(entity.getUnitPrice())
                .movementDate(entity.getMovementDate())
                .referenceNo(entity.getReferenceNo())
                .description(entity.getDescription())
                .build();
    }

    public List<StockMovementDto> toDtoList(List<StockMovementEntity> entities) {
        return entities.stream()
                .map(this::toDto)
                .toList();
    }

    // Yeni kayıt için: DTO + bulunmuş ProductTypeEntity -> yeni Entity
    public StockMovementEntity toEntity(StockMovementDto dto, ProductTypeEntity productType) {
        StockMovementEntity entity = new StockMovementEntity();
        updateEntity(entity, dto, productType);
        return entity;
    }

    // Güncelleme için: mevcut Entity'nin alanlarını DTO'dan gelen değerlerle değiştirir.
    // id ve BaseEntity alanlarına (insert/update bilgileri, isDeleted) dokunmaz.
    // movementDate gönderilmemişse mevcut tarih korunur (yeni kayıtta varsayılanı service atar).
    public void updateEntity(StockMovementEntity entity, StockMovementDto dto, ProductTypeEntity productType) {
        entity.setProductType(productType);
        entity.setMovementType(dto.getMovementType());
        entity.setQuantity(dto.getQuantity());
        entity.setUnitPrice(dto.getUnitPrice());
        if (dto.getMovementDate() != null) {
            entity.setMovementDate(dto.getMovementDate());
        }
        entity.setReferenceNo(dto.getReferenceNo());
        entity.setDescription(dto.getDescription());
    }
}
