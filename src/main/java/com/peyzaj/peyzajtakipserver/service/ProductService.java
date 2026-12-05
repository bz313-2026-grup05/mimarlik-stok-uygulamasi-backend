package com.peyzaj.peyzajtakipserver.service;

import com.peyzaj.peyzajtakipserver.Dtos.ProductDto;

import java.util.List;

public interface ProductService {
    ProductDto create(ProductDto productDto);
    ProductDto getById(Long id);
    List<ProductDto> getAll();
    List<ProductDto> getAllByCategoryId(Long categoryId);
    ProductDto update(Long id, ProductDto productDto);
    void delete(Long id);
}
