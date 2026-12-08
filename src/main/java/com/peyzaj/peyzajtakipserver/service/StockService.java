package com.peyzaj.peyzajtakipserver.service;

import com.peyzaj.peyzajtakipserver.Dtos.StockMovementResponseDto;
import com.peyzaj.peyzajtakipserver.Dtos.StockQuantityChangeDto;
import com.peyzaj.peyzajtakipserver.Dtos.StockRequestDto;
import com.peyzaj.peyzajtakipserver.Dtos.StockResponseDto;
import com.peyzaj.peyzajtakipserver.enums.StockStatus;

import java.util.List;

public interface StockService {

    /**
     * Ada göre arama (Türkçe karakter ve büyük/küçük harf duyarsız), kategoriye, duruma ve aktifliğe göre filtreleme.
     * Tüm parametreler opsiyoneldir; active null ise aktif + pasif hepsi döner.
     */
    List<StockResponseDto> list(String name, Long categoryId, StockStatus status, Boolean active);

    StockResponseDto getById(Long id);

    StockResponseDto create(StockRequestDto request);

    StockResponseDto update(Long id, StockRequestDto request);

    /** Soft delete. Stok hareket geçmişi korunur. */
    void delete(Long id);

    /** "+" / "-" butonları: pozitif miktar IN, negatif miktar OUT hareketi oluşturur. */
    StockResponseDto changeQuantity(Long id, StockQuantityChangeDto request);

    /** Kritik seviyedeki veya stokta olmayan aktif stoklar (kritik stok uyarıları ekranı). */
    List<StockResponseDto> listCritical();

    List<StockMovementResponseDto> listMovements(Long id);
}
