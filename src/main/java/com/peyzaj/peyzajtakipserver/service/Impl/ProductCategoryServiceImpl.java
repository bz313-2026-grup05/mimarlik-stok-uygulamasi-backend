package com.peyzaj.peyzajtakipserver.service.Impl;

import com.peyzaj.peyzajtakipserver.Dtos.ProductCategoryDto;
import com.peyzaj.peyzajtakipserver.converter.ProductCategoryConverter;
import com.peyzaj.peyzajtakipserver.entity.ProductCategoryEntity;
import com.peyzaj.peyzajtakipserver.repository.ProductCategoryRepository;
import com.peyzaj.peyzajtakipserver.service.ProductCategoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProductCategoryServiceImpl implements ProductCategoryService {

    private static final int NAME_MAX_LENGTH = 150;
    private static final int DESCRIPTION_MAX_LENGTH = 1000;

    private final ProductCategoryRepository productCategoryRepository;
    private final ProductCategoryConverter productCategoryConverter;

    @Override
    @Transactional
    public ProductCategoryDto create(ProductCategoryDto dto) {
        validate(dto);

        String name = dto.getName().trim();
        if (productCategoryRepository.existsByNameIgnoreCaseAndIsDeletedFalse(name)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Bu isimde bir kategori zaten var: " + name);
        }

        ProductCategoryEntity entity = productCategoryConverter.toEntity(dto);
        return productCategoryConverter.toDto(productCategoryRepository.save(entity));
    }

    @Override
    public ProductCategoryDto getById(Long id) {
        return productCategoryConverter.toDto(findCategory(id));
    }

    @Override
    public List<ProductCategoryDto> getAll() {
        return productCategoryConverter.toDtoList(
                productCategoryRepository.findAllByIsDeletedFalseOrderByNameAsc());
    }

    @Override
    public List<ProductCategoryDto> getAllActive() {
        return productCategoryConverter.toDtoList(
                productCategoryRepository.findAllByIsActiveTrueAndIsDeletedFalseOrderByNameAsc());
    }

    @Override
    @Transactional
    public ProductCategoryDto update(Long id, ProductCategoryDto dto) {
        validate(dto);
        ProductCategoryEntity entity = findCategory(id);

        String name = dto.getName().trim();
        if (productCategoryRepository.existsByNameIgnoreCaseAndIsDeletedFalseAndIdNot(name, id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Bu isimde başka bir kategori zaten var: " + name);
        }

        // Entity transaction içinde yönetildiği için ayrıca save() gerekmez (dirty checking)
        productCategoryConverter.updateEntity(entity, dto);
        return productCategoryConverter.toDto(entity);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        ProductCategoryEntity entity = findCategory(id);

        // Ürünleri olan kategori silinirse ürünler kategorisiz kalır
        long productCount = productCategoryRepository.countActiveProductsByCategoryId(id);
        if (productCount > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Bu kategoriye bağlı " + productCount + " ürün var. Önce ürünleri silin veya başka kategoriye taşıyın.");
        }

        // Soft delete: transaction sonunda otomatik güncellenir
        entity.setIsDeleted(true);
    }

    // ---------- yardımcı metotlar ----------

    private ProductCategoryEntity findCategory(Long id) {
        if (id == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Kategori id zorunludur.");
        }
        return productCategoryRepository.findByIdAndIsDeletedFalse(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Kategori bulunamadı. id: " + id));
    }

    private void validate(ProductCategoryDto dto) {
        if (dto == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Kategori bilgileri boş olamaz.");
        }
        if (dto.getName() == null || dto.getName().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Kategori adı (name) zorunludur.");
        }
        if (dto.getName().trim().length() > NAME_MAX_LENGTH) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Kategori adı en fazla " + NAME_MAX_LENGTH + " karakter olabilir.");
        }
        if (dto.getDescription() != null && dto.getDescription().length() > DESCRIPTION_MAX_LENGTH) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Açıklama en fazla " + DESCRIPTION_MAX_LENGTH + " karakter olabilir.");
        }
    }
}
