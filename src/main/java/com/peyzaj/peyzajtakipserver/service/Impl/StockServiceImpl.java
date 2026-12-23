package com.peyzaj.peyzajtakipserver.service.Impl;

import com.peyzaj.peyzajtakipserver.Dtos.CriticalStockSummaryDto;
import com.peyzaj.peyzajtakipserver.Dtos.StockMovementResponseDto;
import com.peyzaj.peyzajtakipserver.Dtos.StockQuantityChangeDto;
import com.peyzaj.peyzajtakipserver.Dtos.StockRequestDto;
import com.peyzaj.peyzajtakipserver.Dtos.StockResponseDto;
import com.peyzaj.peyzajtakipserver.entity.ProductCategoryEntity;
import com.peyzaj.peyzajtakipserver.entity.ProductEntity;
import com.peyzaj.peyzajtakipserver.entity.StockMovementEntity;
import com.peyzaj.peyzajtakipserver.enums.StockMovementType;
import com.peyzaj.peyzajtakipserver.enums.StockStatus;
import com.peyzaj.peyzajtakipserver.exception.BadRequestException;
import com.peyzaj.peyzajtakipserver.exception.ConflictException;
import com.peyzaj.peyzajtakipserver.exception.ResourceNotFoundException;
import com.peyzaj.peyzajtakipserver.repository.CategoryTypeRepository;
import com.peyzaj.peyzajtakipserver.repository.ProductTypeRepository;
import com.peyzaj.peyzajtakipserver.repository.StockMovementRepository;
import com.peyzaj.peyzajtakipserver.service.StockService;
import com.peyzaj.peyzajtakipserver.util.TextSearchUtil;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.peyzaj.peyzajtakipserver.service.Impl.CategoryServiceImpl.trimToNull;

/**
 * Stok = product_types kaydı. Tabloda miktar kolonu bulunmadığından güncel miktar
 * stock_movements tablosundaki hareketlerin toplamından hesaplanır; her miktar değişikliği yeni bir hareket kaydıdır.
 */
@Service
@Transactional(readOnly = true)
public class StockServiceImpl implements StockService {

    private static final Set<StockMovementType> PLUS_TYPES = EnumSet.of(StockMovementType.IN, StockMovementType.RETURN);
    private static final StockMovementType MINUS_TYPE = StockMovementType.OUT;
    /** Ad filtresi Türkçe karakter duyarsız olması için Java tarafında uygulanır; sorgu tüm kayıtları getirir. */
    private static final String ALL = "%";

    private final ProductTypeRepository productTypeRepository;
    private final CategoryTypeRepository categoryRepository;
    private final StockMovementRepository movementRepository;
    private final StockAlertNotifier alertNotifier;
    private final Long defaultUnitId;
    private final Integer defaultCriticalLevel;

    public StockServiceImpl(ProductTypeRepository productTypeRepository,
                            CategoryTypeRepository categoryRepository,
                            StockMovementRepository movementRepository,
                            StockAlertNotifier alertNotifier,
                            @Value("${stock.default-unit-id:1}") Long defaultUnitId,
                            @Value("${stock.default-critical-level:10}") Integer defaultCriticalLevel) {
        this.productTypeRepository = productTypeRepository;
        this.categoryRepository = categoryRepository;
        this.movementRepository = movementRepository;
        this.alertNotifier = alertNotifier;
        this.defaultUnitId = defaultUnitId;
        this.defaultCriticalLevel = defaultCriticalLevel;
    }

    // ---------------------------------------------------------------- sorgular

    @Override
    public List<StockResponseDto> list(String name, Long categoryId, StockStatus status, Boolean active) {
        List<ProductEntity> products = (categoryId == null
                ? productTypeRepository.searchByNamePattern(ALL)
                : productTypeRepository.searchByCategoryAndNamePattern(categoryId, ALL))
                .stream()
                .filter(p -> active == null || active.equals(Boolean.TRUE.equals(p.getIsActive())))
                .filter(p -> TextSearchUtil.containsIgnoringTurkish(p.getName(), name))
                .toList();

        List<StockResponseDto> result = toDtos(products);
        if (status != null) {
            result = result.stream().filter(s -> s.getStatus() == status).toList();
        }
        return result;
    }

    @Override
    public StockResponseDto getById(Long id) {
        return toDtos(List.of(findOrThrow(id))).get(0);
    }

    @Override
    public List<StockResponseDto> listCritical(String name, Long categoryId, StockStatus status) {
        if (status == StockStatus.YETERLI) {
            throw new BadRequestException("Kritik stok listesinde status yalnız KRITIK veya STOKTA_YOK olabilir.");
        }
        return list(name, categoryId, null, true).stream()
                .filter(s -> s.getStatus().isAlert())
                .filter(s -> status == null || s.getStatus() == status)
                // en acil olan (miktar / kritik seviye oranı en düşük) önce
                .sorted(Comparator.comparing(StockServiceImpl::fillRatio))
                .toList();
    }

    @Override
    public CriticalStockSummaryDto criticalSummary() {
        List<StockResponseDto> alerts = listCritical(null, null, null);
        long outOfStock = alerts.stream().filter(s -> s.getStatus() == StockStatus.STOKTA_YOK).count();
        return new CriticalStockSummaryDto(alerts.size() - outOfStock, outOfStock, alerts.size());
    }

    @Override
    public Map<Long, StockResponseDto> findByIds(Collection<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Map.of();
        }
        List<ProductEntity> products = productTypeRepository.findAllById(ids).stream()
                .filter(p -> !Boolean.TRUE.equals(p.getIsDeleted()))
                .toList();
        return toDtos(products).stream().collect(Collectors.toMap(StockResponseDto::getId, Function.identity()));
    }

    @Override
    public List<StockMovementResponseDto> listMovements(Long id) {
        findOrThrow(id);
        return movementRepository.findByProductTypeId(id).stream()
                .map(m -> StockMovementResponseDto.builder()
                        .id(m.getId())
                        .stockId(id)
                        .movementType(m.getMovementType())
                        .quantity(normalize(m.getQuantity()))
                        .unitPrice(m.getUnitPrice() == null ? null : normalize(m.getUnitPrice()))
                        .movementDate(m.getMovementDate())
                        .referenceNo(m.getReferenceNo())
                        .description(m.getDescription())
                        .insertUserId(m.getInsertUserId())
                        .build())
                .toList();
    }

    // ---------------------------------------------------------------- yazma işlemleri

    @Override
    @Transactional
    public StockResponseDto create(StockRequestDto request) {
        ProductCategoryEntity category = findUsableCategory(request.getCategoryId());
        String name = normalizeName(request.getName());
        ensureNameIsUniqueInCategory(name, category.getId(), null);

        ProductEntity entity = new ProductEntity();
        entity.setName(name);
        entity.setDescription(trimToNull(request.getDescription()));
        entity.setCategory(category);
        entity.setUnitId(request.getUnitId() != null ? request.getUnitId() : defaultUnitId);
        entity.setImageUrl(trimToNull(request.getImageUrl()));
        entity.setMinStockLevel(request.getMinStockLevel() != null ? request.getMinStockLevel() : defaultCriticalLevel);
        entity.setIsActive(request.getIsActive() == null || request.getIsActive());
        ProductEntity saved = productTypeRepository.save(entity);

        BigDecimal initial = request.getQuantity();
        if (initial != null && initial.signum() > 0) {
            addMovement(saved, StockMovementType.IN, initial, null, "Başlangıç stoğu");
        }
        BigDecimal quantity = initial == null ? BigDecimal.ZERO : initial;
        alertNotifier.onStockStatusChanged(saved, quantity, null, StockStatus.of(quantity, saved.getMinStockLevel()));
        return toDtos(List.of(saved)).get(0);
    }

    @Override
    @Transactional
    public StockResponseDto update(Long id, StockRequestDto request) {
        ProductEntity entity = productTypeRepository.findNotDeletedByIdForUpdate(id)
                .orElseThrow(() -> notFound(id));

        BigDecimal currentQty = currentQuantity(id);
        requireExpected(request.getExpectedQuantity(), currentQty);
        StockStatus before = Boolean.TRUE.equals(entity.getIsActive())
                ? StockStatus.of(currentQty, entity.getMinStockLevel()) : null;

        Long currentCategoryId = entity.getCategory().getId();
        ProductCategoryEntity targetCategory = request.getCategoryId().equals(currentCategoryId)
                ? entity.getCategory()
                : findUsableCategory(request.getCategoryId());
        String name = normalizeName(request.getName());
        ensureNameIsUniqueInCategory(name, targetCategory.getId(), id);

        entity.setCategory(targetCategory);
        entity.setName(name);
        if (request.getDescription() != null) {
            entity.setDescription(trimToNull(request.getDescription()));
        }
        if (request.getUnitId() != null) {
            entity.setUnitId(request.getUnitId());
        }
        if (request.getImageUrl() != null) {
            entity.setImageUrl(trimToNull(request.getImageUrl()));
        }
        if (request.getMinStockLevel() != null) {
            entity.setMinStockLevel(request.getMinStockLevel());
        }
        if (request.getIsActive() != null) {
            entity.setIsActive(request.getIsActive());
        }
        ProductEntity saved = productTypeRepository.save(entity);

        BigDecimal newQty = currentQty;
        if (request.getQuantity() != null) {
            BigDecimal delta = request.getQuantity().subtract(currentQty);
            if (delta.signum() != 0) {
                addMovement(saved, StockMovementType.ADJUSTMENT, delta, null,
                        "Stok düzeltme: " + normalize(currentQty).toPlainString() + " -> "
                                + normalize(request.getQuantity()).toPlainString());
                newQty = request.getQuantity();
            }
        }
        // Miktar, kritik seviye veya aktiflik değişimi durumu kötüleştirdiyse bildirim oluşur.
        alertNotifier.onStockStatusChanged(saved, newQty, before, StockStatus.of(newQty, saved.getMinStockLevel()));
        return toDtos(List.of(saved)).get(0);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        ProductEntity entity = findOrThrow(id);
        entity.setIsDeleted(true);
        entity.setIsActive(false);
        productTypeRepository.save(entity);
    }

    @Override
    @Transactional
    public StockResponseDto changeQuantity(Long id, StockQuantityChangeDto request) {
        BigDecimal amount = request.getAmount();
        if (amount.signum() == 0) {
            throw new BadRequestException("Miktar sıfır olamaz.");
        }
        // Satır kilidi: aynı stok için eşzamanlı +/- işlemleri sırayla işlenir, stok eksiye düşmez.
        ProductEntity entity = productTypeRepository.findNotDeletedByIdForUpdate(id)
                .orElseThrow(() -> notFound(id));
        if (!Boolean.TRUE.equals(entity.getIsActive())) {
            throw new BadRequestException("Pasif durumdaki stok için miktar değişikliği yapılamaz.");
        }

        BigDecimal current = currentQuantity(id);
        requireExpected(request.getExpectedQuantity(), current);
        if (amount.signum() > 0) {
            addMovement(entity, StockMovementType.IN, amount, request.getReferenceNo(), request.getDescription());
        } else {
            BigDecimal out = amount.negate();
            if (out.compareTo(current) > 0) {
                throw new BadRequestException("Yetersiz stok. Mevcut miktar: " + normalize(current).toPlainString()
                        + ", düşülmek istenen: " + normalize(out).toPlainString());
            }
            addMovement(entity, StockMovementType.OUT, out, request.getReferenceNo(), request.getDescription());
        }
        BigDecimal newQty = current.add(amount);
        alertNotifier.onStockStatusChanged(entity, newQty,
                StockStatus.of(current, entity.getMinStockLevel()), StockStatus.of(newQty, entity.getMinStockLevel()));
        return toDtos(List.of(entity)).get(0);
    }

    // ---------------------------------------------------------------- yardımcılar

    private List<StockResponseDto> toDtos(List<ProductEntity> products) {
        if (products.isEmpty()) {
            return List.of();
        }
        List<Long> ids = products.stream().map(ProductEntity::getId).toList();
        Map<Long, BigDecimal> quantities = movementRepository
                .sumQuantitiesByProductTypeIds(ids, PLUS_TYPES, MINUS_TYPE).stream()
                .collect(Collectors.toMap(StockMovementRepository.StockQuantityView::getProductTypeId,
                        StockMovementRepository.StockQuantityView::getQuantity));

        List<Long> categoryIds = products.stream().map(p -> p.getCategory().getId()).distinct().toList();
        Map<Long, ProductCategoryEntity> categories = categoryRepository.findAllByIdIn(categoryIds).stream()
                .collect(Collectors.toMap(ProductCategoryEntity::getId, Function.identity()));

        return products.stream().map(p -> {
            BigDecimal qty = normalize(quantities.getOrDefault(p.getId(), BigDecimal.ZERO));
            StockStatus status = StockStatus.of(qty, p.getMinStockLevel());
            ProductCategoryEntity category = categories.get(p.getCategory().getId());
            return StockResponseDto.builder()
                    .id(p.getId())
                    .name(p.getName())
                    .description(p.getDescription())
                    .categoryId(p.getCategory().getId())
                    .categoryName(category == null ? null : category.getName())
                    .unitId(p.getUnitId())
                    .imageUrl(p.getImageUrl())
                    .quantity(qty)
                    .minStockLevel(p.getMinStockLevel())
                    .status(status)
                    .statusLabel(status.getLabel())
                    .isActive(p.getIsActive())
                    .insertDateTime(p.getInsertDateTime())
                    .lastUpdateDateTime(p.getLastUpdateDateTime())
                    .build();
        }).toList();
    }

    private static void requireExpected(BigDecimal expected, BigDecimal current) {
        if (expected != null && expected.compareTo(current) != 0) {
            throw new ConflictException("Stok bu sırada değişti. Güncel miktar: " + normalize(current).toPlainString()
                    + ". Kontrol edip tekrar deneyin.");
        }
    }

    private BigDecimal currentQuantity(Long productTypeId) {
        BigDecimal sum = movementRepository.sumQuantityByProductTypeId(productTypeId, PLUS_TYPES, MINUS_TYPE);
        return sum == null ? BigDecimal.ZERO : sum;
    }

    private void addMovement(ProductEntity product, StockMovementType type, BigDecimal quantity,
                             String referenceNo, String description) {
        StockMovementEntity movement = new StockMovementEntity();
        movement.setProduct(product);
        movement.setMovementType(type);
        movement.setQuantity(quantity);
        movement.setMovementDate(LocalDateTime.now());
        movement.setReferenceNo(trimToNull(referenceNo));
        movement.setDescription(trimToNull(description));
        movementRepository.save(movement);
    }

    /**
     * Aynı kategoride (silinmemiş) aynı adlı ikinci ürün olamaz; Türkçe karakter ve büyük/küçük harf duyarsız
     * ("Selvi" ile "SELVİ" aynı kabul edilir). Farklı kategorilerde aynı ad kullanılabilir. excludeId güncellenen kayıttır.
     */
    private void ensureNameIsUniqueInCategory(String name, Long categoryId, Long excludeId) {
        boolean exists = productTypeRepository.searchByCategoryAndNamePattern(categoryId, ALL).stream()
                .filter(p -> excludeId == null || !excludeId.equals(p.getId()))
                .anyMatch(p -> TextSearchUtil.equalsIgnoringTurkish(p.getName(), name));
        if (exists) {
            throw new ConflictException("Bu kategoride '" + name + "' adlı (veya aynı yazılışlı) bir ürün zaten mevcut.");
        }
    }

    private ProductCategoryEntity findUsableCategory(Long categoryId) {
        ProductCategoryEntity category = categoryRepository.findNotDeletedById(categoryId)
                .orElseThrow(() -> new BadRequestException("Geçersiz kategori. id=" + categoryId));
        if (!Boolean.TRUE.equals(category.getIsActive())) {
            throw new BadRequestException("Pasif bir kategoriye stok atanamaz. id=" + categoryId);
        }
        return category;
    }

    private ProductEntity findOrThrow(Long id) {
        return productTypeRepository.findNotDeletedById(id).orElseThrow(() -> notFound(id));
    }

    private static ResourceNotFoundException notFound(Long id) {
        return new ResourceNotFoundException("Stok bulunamadı. id=" + id);
    }

    private static String normalizeName(String raw) {
        String name = raw == null ? "" : raw.trim().replaceAll("\\s+", " ");
        if (name.isEmpty()) {
            throw new BadRequestException("Ürün adı boş olamaz.");
        }
        return name;
    }

    /** 120.0000 -> 120 ; bilimsel gösterime (1.2E+2) düşmeden sadeleştirir. */
    private static BigDecimal normalize(BigDecimal value) {
        BigDecimal stripped = value.stripTrailingZeros();
        return stripped.scale() < 0 ? stripped.setScale(0) : stripped;
    }

    private static double fillRatio(StockResponseDto s) {
        int min = s.getMinStockLevel() == null || s.getMinStockLevel() == 0 ? 1 : s.getMinStockLevel();
        return s.getQuantity().doubleValue() / min;
    }
}
