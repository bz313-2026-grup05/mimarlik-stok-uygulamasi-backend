package com.peyzaj.peyzajtakipserver.service;

import com.peyzaj.peyzajtakipserver.Dtos.CriticalStockSummaryDto;
import com.peyzaj.peyzajtakipserver.Dtos.StockMovementResponseDto;
import com.peyzaj.peyzajtakipserver.Dtos.StockQuantityChangeDto;
import com.peyzaj.peyzajtakipserver.Dtos.StockRequestDto;
import com.peyzaj.peyzajtakipserver.Dtos.StockResponseDto;
import com.peyzaj.peyzajtakipserver.enums.StockStatus;

import java.util.Collection;
import java.util.List;
import java.util.Map;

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

    /**
     * Kritik seviyedeki ve/veya stokta olmayan aktif ürünler (kritik stok uyarıları ekranı), en acil olan önce.
     * status null ise ikisi birlikte; KRITIK veya STOKTA_YOK verilirse yalnız o durum. YETERLI geçersizdir.
     */
    List<StockResponseDto> listCritical(String name, Long categoryId, StockStatus status);

    CriticalStockSummaryDto criticalSummary();

    /** Silinmemiş ürünlerin güncel stok bilgisi, id'ye göre. Bulunamayan/silinmiş id'ler sonuçta yer almaz. */
    Map<Long, StockResponseDto> findByIds(Collection<Long> ids);

    List<StockMovementResponseDto> listMovements(Long id);
}
