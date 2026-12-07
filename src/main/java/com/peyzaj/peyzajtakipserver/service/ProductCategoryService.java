package com.peyzaj.peyzajtakipserver.service;

import com.peyzaj.peyzajtakipserver.Dtos.ProductCategoryDto;

import java.util.List;

public interface ProductCategoryService {

    // Create
    ProductCategoryDto create(ProductCategoryDto productCategoryDto);

    // Read
    ProductCategoryDto getById(Long id);

    List<ProductCategoryDto> getAll();

    // Sadece aktif kategoriler (ör. ürün eklerken kategori seçimi için)
    List<ProductCategoryDto> getAllActive();

    // Update
    ProductCategoryDto update(Long id, ProductCategoryDto productCategoryDto);

    // Delete (soft delete: isDeleted = true)
    void delete(Long id);
}
