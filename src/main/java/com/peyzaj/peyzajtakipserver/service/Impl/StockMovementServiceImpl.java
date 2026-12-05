package com.peyzaj.peyzajtakipserver.service.Impl;

import com.peyzaj.peyzajtakipserver.Dtos.StockMovementDto;
import com.peyzaj.peyzajtakipserver.converter.StockMovementConverter;
import com.peyzaj.peyzajtakipserver.entity.ProductTypeEntity;
import com.peyzaj.peyzajtakipserver.entity.StockMovementEntity;
import com.peyzaj.peyzajtakipserver.enums.StockMovementType;
import com.peyzaj.peyzajtakipserver.repository.ProductTypeRepository;
import com.peyzaj.peyzajtakipserver.repository.StockMovementRepository;
import com.peyzaj.peyzajtakipserver.service.StockMovementService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StockMovementServiceImpl implements StockMovementService {

    private static final int REFERENCE_NO_MAX_LENGTH = 100;
    private static final int DESCRIPTION_MAX_LENGTH = 1000;

    private final StockMovementRepository stockMovementRepository;
    private final ProductTypeRepository productTypeRepository;
    private final StockMovementConverter stockMovementConverter;

    @Override
    @Transactional
    public StockMovementDto create(StockMovementDto dto) {
        validate(dto);
        ProductTypeEntity productType = findActiveProductType(dto.getProductTypeId());

        // Yeni hareket sonrası stok eksiye düşmemeli (OUT için)
        checkStockNotNegative(productType,
                currentStock(productType.getId()).add(signedQuantity(dto.getMovementType(), dto.getQuantity())));

        StockMovementEntity entity = stockMovementConverter.toEntity(dto, productType);
        if (entity.getMovementDate() == null) {
            entity.setMovementDate(LocalDateTime.now());
        }

        return stockMovementConverter.toDto(stockMovementRepository.save(entity));
    }

    @Override
    public StockMovementDto getById(Long id) {
        return stockMovementConverter.toDto(findStockMovement(id));
    }

    @Override
    public List<StockMovementDto> getAll() {
        return stockMovementConverter.toDtoList(
                stockMovementRepository.findAllByIsDeletedFalseOrderByMovementDateDesc());
    }

    @Override
    public List<StockMovementDto> getAllByProductTypeId(Long productTypeId) {
        findProductType(productTypeId);
        return stockMovementConverter.toDtoList(
                stockMovementRepository.findAllByProductType_IdAndIsDeletedFalseOrderByMovementDateDesc(productTypeId));
    }

    @Override
    public List<StockMovementDto> getAllByMovementType(StockMovementType movementType) {
        if (movementType == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Hareket tipi (movementType) zorunludur.");
        }
        return stockMovementConverter.toDtoList(
                stockMovementRepository.findAllByMovementTypeAndIsDeletedFalseOrderByMovementDateDesc(movementType));
    }

    @Override
    public BigDecimal getCurrentStock(Long productTypeId) {
        findProductType(productTypeId);
        return currentStock(productTypeId);
    }

    @Override
    @Transactional
    public StockMovementDto update(Long id, StockMovementDto dto) {
        validate(dto);
        StockMovementEntity entity = findStockMovement(id);

        ProductTypeEntity oldProductType = entity.getProductType();
        BigDecimal oldSigned = signedQuantity(entity.getMovementType(), entity.getQuantity());
        BigDecimal newSigned = signedQuantity(dto.getMovementType(), dto.getQuantity());

        ProductTypeEntity newProductType;
        if (Objects.equals(oldProductType.getId(), dto.getProductTypeId())) {
            // Ürün değişmiyor: eski hareketin etkisini çıkar, yenisini ekle
            newProductType = oldProductType;
            checkStockNotNegative(newProductType,
                    currentStock(newProductType.getId()).subtract(oldSigned).add(newSigned));
        } else {
            // Ürün değişiyor: eski üründen hareket kalkar, yeni ürüne eklenir; ikisi de eksiye düşmemeli
            newProductType = findActiveProductType(dto.getProductTypeId());
            checkStockNotNegative(oldProductType,
                    currentStock(oldProductType.getId()).subtract(oldSigned));
            checkStockNotNegative(newProductType,
                    currentStock(newProductType.getId()).add(newSigned));
        }

        // movementDate gönderilmezse converter mevcut tarihi korur.
        // Entity transaction içinde yönetildiği için ayrıca save() gerekmez (dirty checking).
        stockMovementConverter.updateEntity(entity, dto, newProductType);
        return stockMovementConverter.toDto(entity);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        StockMovementEntity entity = findStockMovement(id);

        // Örn. bir IN hareketi silinince stok eksiye düşmemeli
        checkStockNotNegative(entity.getProductType(),
                currentStock(entity.getProductType().getId())
                        .subtract(signedQuantity(entity.getMovementType(), entity.getQuantity())));

        // Soft delete: transaction sonunda otomatik güncellenir
        entity.setIsDeleted(true);
    }

    // ---------- yardımcı metotlar ----------

    private StockMovementEntity findStockMovement(Long id) {
        if (id == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Stok hareketi id zorunludur.");
        }
        return stockMovementRepository.findByIdAndIsDeletedFalse(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Stok hareketi bulunamadı. id: " + id));
    }

    private ProductTypeEntity findProductType(Long productTypeId) {
        if (productTypeId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ürün tipi (productTypeId) zorunludur.");
        }
        return productTypeRepository.findByIdAndIsDeletedFalse(productTypeId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Ürün tipi bulunamadı. id: " + productTypeId));
    }

    // Yeni hareket eklenecek ürün tipi aktif olmalı
    private ProductTypeEntity findActiveProductType(Long productTypeId) {
        ProductTypeEntity productType = findProductType(productTypeId);
        if (!Boolean.TRUE.equals(productType.getIsActive())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Pasif ürün tipine stok hareketi eklenemez. id: " + productTypeId);
        }
        return productType;
    }

    private BigDecimal currentStock(Long productTypeId) {
        return stockMovementRepository.calculateCurrentStock(productTypeId, StockMovementType.OUT);
    }

    // OUT stoğu azaltır (negatif), diğer tipler artırır (pozitif)
    private BigDecimal signedQuantity(StockMovementType type, BigDecimal quantity) {
        return type == StockMovementType.OUT ? quantity.negate() : quantity;
    }

    private void checkStockNotNegative(ProductTypeEntity productType, BigDecimal stockAfter) {
        if (stockAfter.compareTo(BigDecimal.ZERO) < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Yetersiz stok. Ürün: " + productType.getName()
                            + ", işlem sonrası stok: " + stockAfter.stripTrailingZeros().toPlainString());
        }
    }

    private void validate(StockMovementDto dto) {
        if (dto == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Stok hareketi bilgileri boş olamaz.");
        }
        if (dto.getMovementType() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Hareket tipi (movementType) zorunludur.");
        }
        if (dto.getQuantity() == null || dto.getQuantity().compareTo(BigDecimal.ZERO) <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Miktar (quantity) sıfırdan büyük olmalıdır.");
        }
        if (dto.getUnitPrice() != null && dto.getUnitPrice().compareTo(BigDecimal.ZERO) < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Birim fiyat (unitPrice) negatif olamaz.");
        }
        if (dto.getReferenceNo() != null && dto.getReferenceNo().length() > REFERENCE_NO_MAX_LENGTH) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Referans no en fazla " + REFERENCE_NO_MAX_LENGTH + " karakter olabilir.");
        }
        if (dto.getDescription() != null && dto.getDescription().length() > DESCRIPTION_MAX_LENGTH) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Açıklama en fazla " + DESCRIPTION_MAX_LENGTH + " karakter olabilir.");
        }
    }
}
