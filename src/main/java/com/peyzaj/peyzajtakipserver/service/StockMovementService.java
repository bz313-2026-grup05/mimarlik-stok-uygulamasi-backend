package com.peyzaj.peyzajtakipserver.service;

import com.peyzaj.peyzajtakipserver.Dtos.StockMovementDto;
import com.peyzaj.peyzajtakipserver.enums.StockMovementType;

import java.math.BigDecimal;
import java.util.List;

public interface StockMovementService {

    // Create
    StockMovementDto create(StockMovementDto stockMovementDto);

    // Read
    StockMovementDto getById(Long id);

    List<StockMovementDto> getAll();

    List<StockMovementDto> getAllByProductTypeId(Long productTypeId);

    List<StockMovementDto> getAllByMovementType(StockMovementType movementType);

    // Ürün tipinin hareketlerden hesaplanan mevcut stok miktarı
    BigDecimal getCurrentStock(Long productTypeId);

    // Update
    StockMovementDto update(Long id, StockMovementDto stockMovementDto);

    // Delete (soft delete: isDeleted = true)
    void delete(Long id);
}
