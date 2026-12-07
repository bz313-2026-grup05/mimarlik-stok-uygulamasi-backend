package com.peyzaj.peyzajtakipserver.service.Impl;

import com.peyzaj.peyzajtakipserver.Dtos.ProductDto;
import com.peyzaj.peyzajtakipserver.converter.ProductConverter;
import com.peyzaj.peyzajtakipserver.entity.ProductCategoryEntity;
import com.peyzaj.peyzajtakipserver.entity.ProductEntity;
import com.peyzaj.peyzajtakipserver.repository.ProductCategoryRepository;
import com.peyzaj.peyzajtakipserver.repository.ProductRepository;
import com.peyzaj.peyzajtakipserver.service.ProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProductServiceImpl implements ProductService {

    private static final int NAME_MAX_LENGTH = 150;
    private static final int DESCRIPTION_MAX_LENGTH = 1000;
    private static final int IMAGE_URL_MAX_LENGTH = 500;

    private final ProductRepository productRepository;
    private final ProductCategoryRepository categoryRepository;
    private final ProductConverter productConverter;

    @Override
    @Transactional
    public ProductDto create(ProductDto dto) {
        validate(dto);
        ProductCategoryEntity category = findActiveCategory(dto.getCategoryId());
        ProductEntity product = productConverter.toEntity(dto, category);
        return productConverter.toDto(productRepository.save(product));
    }

    @Override
    public ProductDto getById(Long id) {
        return productConverter.toDto(findProduct(id));
    }

    @Override
    public List<ProductDto> getAll() {
        return productConverter.toDtoList(productRepository.findAllByIsDeletedFalseOrderByNameAsc());
    }

    @Override
    public List<ProductDto> getAllByCategoryId(Long categoryId) {
        findCategory(categoryId);
        return productConverter.toDtoList(
                productRepository.findAllByCategory_IdAndIsDeletedFalseOrderByNameAsc(categoryId));
    }

    @Override
    @Transactional
    public ProductDto update(Long id, ProductDto dto) {
        validate(dto);
        ProductEntity product = findProduct(id);
        ProductCategoryEntity category = findActiveCategory(dto.getCategoryId());
        productConverter.updateEntity(product, dto, category);
        return productConverter.toDto(product);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        findProduct(id).setIsDeleted(true);
    }

    private ProductEntity findProduct(Long id) {
        if (id == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ürün id zorunludur.");
        }
        return productRepository.findByIdAndIsDeletedFalse(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ürün bulunamadı. id: " + id));
    }

    private ProductCategoryEntity findCategory(Long categoryId) {
        if (categoryId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Kategori id zorunludur.");
        }
        return categoryRepository.findByIdAndIsDeletedFalse(categoryId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Kategori bulunamadı. id: " + categoryId));
    }

    private ProductCategoryEntity findActiveCategory(Long categoryId) {
        ProductCategoryEntity category = findCategory(categoryId);
        if (!Boolean.TRUE.equals(category.getIsActive())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Pasif kategoriye ürün eklenemez. id: " + categoryId);
        }
        return category;
    }

    private void validate(ProductDto dto) {
        if (dto == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ürün bilgileri boş olamaz.");
        }
        if (dto.getName() == null || dto.getName().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ürün adı zorunludur.");
        }
        if (dto.getName().trim().length() > NAME_MAX_LENGTH) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Ürün adı en fazla " + NAME_MAX_LENGTH + " karakter olabilir.");
        }
        if (dto.getCategoryId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Kategori id zorunludur.");
        }
        if (dto.getUnitId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Birim id zorunludur.");
        }
        if (dto.getDescription() != null && dto.getDescription().length() > DESCRIPTION_MAX_LENGTH) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Açıklama en fazla " + DESCRIPTION_MAX_LENGTH + " karakter olabilir.");
        }
        if (dto.getImageUrl() != null && dto.getImageUrl().length() > IMAGE_URL_MAX_LENGTH) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Görsel adresi en fazla " + IMAGE_URL_MAX_LENGTH + " karakter olabilir.");
        }
        if (dto.getMinStockLevel() != null && dto.getMinStockLevel() < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Minimum stok seviyesi negatif olamaz.");
        }
    }
}
