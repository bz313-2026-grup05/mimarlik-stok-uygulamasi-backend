package com.peyzaj.peyzajtakipserver.service;

import com.peyzaj.peyzajtakipserver.Dtos.CategoryRequestDto;
import com.peyzaj.peyzajtakipserver.Dtos.CategoryResponseDto;
import com.peyzaj.peyzajtakipserver.Dtos.StockResponseDto;

import java.util.List;

public interface CategoryService {

    /**
     * name boşsa tüm kategoriler, doluysa ada göre arama (büyük/küçük harf duyarsız, içerir).
     * active null ise aktif + pasif hepsi, true ise yalnız aktifler, false ise yalnız pasifler döner.
     */
    List<CategoryResponseDto> list(String name, Boolean active);

    CategoryResponseDto getById(Long id);

    CategoryResponseDto create(CategoryRequestDto request);

    CategoryResponseDto update(Long id, CategoryRequestDto request);

    /** Bağlı stok varsa ConflictException fırlatır; yoksa soft delete yapar. */
    void delete(Long id);

    List<StockResponseDto> listStocks(Long categoryId);
}
