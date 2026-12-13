package com.peyzaj.peyzajtakipserver.service.Impl;

import com.peyzaj.peyzajtakipserver.Dtos.CategoryRequestDto;
import com.peyzaj.peyzajtakipserver.Dtos.CategoryResponseDto;
import com.peyzaj.peyzajtakipserver.Dtos.StockResponseDto;
import com.peyzaj.peyzajtakipserver.entity.ProductCategoryEntity;
import com.peyzaj.peyzajtakipserver.exception.BadRequestException;
import com.peyzaj.peyzajtakipserver.exception.ConflictException;
import com.peyzaj.peyzajtakipserver.exception.ResourceNotFoundException;
import com.peyzaj.peyzajtakipserver.repository.CategoryTypeRepository;
import com.peyzaj.peyzajtakipserver.repository.ProductTypeRepository;
import com.peyzaj.peyzajtakipserver.service.CategoryService;
import com.peyzaj.peyzajtakipserver.service.StockService;
import com.peyzaj.peyzajtakipserver.util.TextSearchUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class CategoryServiceImpl implements CategoryService {

    private final CategoryTypeRepository categoryRepository;
    private final ProductTypeRepository productTypeRepository;
    private final StockService stockService;

    public CategoryServiceImpl(CategoryTypeRepository categoryRepository,
                               ProductTypeRepository productTypeRepository,
                               StockService stockService) {
        this.categoryRepository = categoryRepository;
        this.productTypeRepository = productTypeRepository;
        this.stockService = stockService;
    }

    @Override
    public List<CategoryResponseDto> list(String name, Boolean active) {
        // Ad filtresi Türkçe karakter duyarsız olması için Java tarafında uygulanır.
        List<ProductCategoryEntity> categories = categoryRepository.findAllNotDeleted();

        Map<Long, Long> counts = productTypeRepository.countNotDeletedGroupedByCategory().stream()
                .collect(Collectors.toMap(ProductTypeRepository.CategoryStockCountView::getCategoryId,
                        ProductTypeRepository.CategoryStockCountView::getStockCount));

        return categories.stream()
                .filter(c -> active == null || active.equals(Boolean.TRUE.equals(c.getIsActive())))
                .filter(c -> TextSearchUtil.containsIgnoringTurkish(c.getName(), name))
                .map(c -> toDto(c, counts.getOrDefault(c.getId(), 0L)))
                .toList();
    }

    @Override
    public CategoryResponseDto getById(Long id) {
        ProductCategoryEntity category = findOrThrow(id);
        return toDto(category, productTypeRepository.countNotDeletedByCategoryId(id));
    }

    @Override
    @Transactional
    public CategoryResponseDto create(CategoryRequestDto request) {
        String name = normalizeName(request.getName());
        ensureNameIsUnique(name, null);

        ProductCategoryEntity entity = new ProductCategoryEntity();
        entity.setName(name);
        entity.setDescription(trimToNull(request.getDescription()));
        entity.setIsActive(request.getIsActive() == null || request.getIsActive());

        ProductCategoryEntity saved = categoryRepository.save(entity);
        return toDto(saved, 0L);
    }

    @Override
    @Transactional
    public CategoryResponseDto update(Long id, CategoryRequestDto request) {
        ProductCategoryEntity entity = findOrThrow(id);
        String name = normalizeName(request.getName());
        ensureNameIsUnique(name, id);

        long stockCount = productTypeRepository.countNotDeletedByCategoryId(id);
        boolean deactivating = Boolean.FALSE.equals(request.getIsActive()) && Boolean.TRUE.equals(entity.getIsActive());
        if (deactivating && stockCount > 0) {
            throw new ConflictException("Bu kategoriye bağlı " + stockCount
                    + " stok bulunduğu için kategori pasife alınamaz. Önce stokları başka bir kategoriye taşıyın veya silin.");
        }

        entity.setName(name);
        entity.setDescription(trimToNull(request.getDescription()));
        if (request.getIsActive() != null) {
            entity.setIsActive(request.getIsActive());
        }

        ProductCategoryEntity saved = categoryRepository.save(entity);
        return toDto(saved, stockCount);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        ProductCategoryEntity entity = findOrThrow(id);
        long stockCount = productTypeRepository.countNotDeletedByCategoryId(id);
        if (stockCount > 0) {
            throw new ConflictException("Bu kategoriye bağlı " + stockCount
                    + " stok bulunduğu için kategori silinemez. Önce stokları başka bir kategoriye taşıyın veya silin.");
        }
        entity.setIsDeleted(true);
        entity.setIsActive(false);
        categoryRepository.save(entity);
    }

    @Override
    public List<StockResponseDto> listStocks(Long categoryId) {
        findOrThrow(categoryId);
        return stockService.list(null, categoryId, null, null);
    }

    /**
     * Silinmemiş kategoriler arasında ad benzersizliği; Türkçe karakter ve büyük/küçük harf duyarsız
     * ("Ağaçlar" ile "agaclar" aynı kabul edilir). excludeId güncellenen kaydın kendisidir.
     */
    private void ensureNameIsUnique(String name, Long excludeId) {
        boolean exists = categoryRepository.findAllNotDeleted().stream()
                .filter(c -> excludeId == null || !excludeId.equals(c.getId()))
                .anyMatch(c -> TextSearchUtil.equalsIgnoringTurkish(c.getName(), name));
        if (exists) {
            throw new ConflictException("'" + name + "' adlı (veya aynı yazılışlı) bir kategori zaten mevcut.");
        }
    }

    private ProductCategoryEntity findOrThrow(Long id) {
        return categoryRepository.findNotDeletedById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Kategori bulunamadı. id=" + id));
    }

    private static String normalizeName(String raw) {
        String name = raw == null ? "" : raw.trim().replaceAll("\\s+", " ");
        if (name.isEmpty()) {
            throw new BadRequestException("Kategori adı boş olamaz.");
        }
        return name;
    }

    private static CategoryResponseDto toDto(ProductCategoryEntity c, long stockCount) {
        return CategoryResponseDto.builder()
                .id(c.getId())
                .name(c.getName())
                .description(c.getDescription())
                .isActive(c.getIsActive())
                .stockCount(stockCount)
                .insertDateTime(c.getInsertDateTime())
                .lastUpdateDateTime(c.getLastUpdateDateTime())
                .build();
    }

    static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    static String trimToNull(String s) {
        return isBlank(s) ? null : s.trim();
    }
}
