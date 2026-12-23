package com.peyzaj.peyzajtakipserver.service.Impl;

import com.peyzaj.peyzajtakipserver.Dtos.CriticalStockSummaryDto;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** Stok servis kuralları; veritabanı yerine Mockito ile sahte repository kullanılır. */
@ExtendWith(MockitoExtension.class)
class StockServiceImplTest {

    private static final long DEFAULT_UNIT_ID = 1L;
    private static final int DEFAULT_CRITICAL_LEVEL = 10;

    @Mock
    private ProductTypeRepository productTypeRepository;
    @Mock
    private CategoryTypeRepository categoryRepository;
    @Mock
    private StockMovementRepository movementRepository;
    @Mock
    private StockAlertNotifier alertNotifier;

    private StockServiceImpl service;

    /** product id -> hareketlerden hesaplanmış miktar (sahte). */
    private final Map<Long, BigDecimal> quantities = new HashMap<>();
    private final List<ProductCategoryEntity> categories = new ArrayList<>();

    @BeforeEach
    void setUp() {
        service = new StockServiceImpl(productTypeRepository, categoryRepository, movementRepository,
                alertNotifier, DEFAULT_UNIT_ID, DEFAULT_CRITICAL_LEVEL);

        lenient().when(movementRepository.sumQuantitiesByProductTypeIds(any(), any(), any()))
                .thenAnswer(inv -> quantities.entrySet().stream().map(e -> view(e.getKey(), e.getValue())).toList());
        lenient().when(movementRepository.sumQuantityByProductTypeId(any(), any(), any()))
                .thenAnswer(inv -> quantities.getOrDefault(inv.<Long>getArgument(0), BigDecimal.ZERO));
        lenient().when(categoryRepository.findAllByIdIn(anyList())).thenAnswer(inv -> categories);
        lenient().when(productTypeRepository.save(any(ProductEntity.class))).thenAnswer(inv -> {
            ProductEntity p = inv.getArgument(0);
            if (p.getId() == null) {
                p.setId(100L);
            }
            return p;
        });
    }

    // ------------------------------------------------------------------ durum kuralı

    @Nested
    class ResolveStatus {
        @Test
        void sifirVeNegatifMiktarStoktaYok() {
            assertThat(StockStatus.of(BigDecimal.ZERO, 10)).isEqualTo(StockStatus.STOKTA_YOK);
            assertThat(StockStatus.of(new BigDecimal("-2"), 10)).isEqualTo(StockStatus.STOKTA_YOK);
            assertThat(StockStatus.of(null, 10)).isEqualTo(StockStatus.STOKTA_YOK);
        }

        @Test
        void kritikSeviyeVeAltiKritik() {
            assertThat(StockStatus.of(new BigDecimal("3"), 10)).isEqualTo(StockStatus.KRITIK);
            assertThat(StockStatus.of(new BigDecimal("10"), 10)).isEqualTo(StockStatus.KRITIK);
        }

        @Test
        void kritikSeviyeUstuYeterli() {
            assertThat(StockStatus.of(new BigDecimal("11"), 10)).isEqualTo(StockStatus.YETERLI);
            assertThat(StockStatus.of(new BigDecimal("1"), null)).isEqualTo(StockStatus.YETERLI);
        }
    }

    // ------------------------------------------------------------------ miktar değişikliği (+ / -)

    @Nested
    class ChangeQuantity {
        @Test
        void artiGirisHareketiOlusturur() {
            ProductEntity selvi = product(1L, "Selvi", 5L, 10, true);
            when(productTypeRepository.findNotDeletedByIdForUpdate(1L)).thenReturn(Optional.of(selvi));

            service.changeQuantity(1L, change("2"));

            StockMovementEntity m = capturedMovement();
            assertThat(m.getMovementType()).isEqualTo(StockMovementType.IN);
            assertThat(m.getQuantity()).isEqualByComparingTo("2");
            assertThat(m.getProduct()).isSameAs(selvi);
        }

        @Test
        void eksiCikisHareketiOlusturur() {
            when(productTypeRepository.findNotDeletedByIdForUpdate(1L))
                    .thenReturn(Optional.of(product(1L, "Selvi", 5L, 10, true)));
            quantities.put(1L, new BigDecimal("3"));

            service.changeQuantity(1L, change("-1"));

            StockMovementEntity m = capturedMovement();
            assertThat(m.getMovementType()).isEqualTo(StockMovementType.OUT);
            assertThat(m.getQuantity()).isEqualByComparingTo("1");
        }

        @Test
        void bildirimTetikleyicisineOncekiVeYeniDurumGonderilir() {
            ProductEntity selvi = product(1L, "Selvi", 5L, 10, true);
            when(productTypeRepository.findNotDeletedByIdForUpdate(1L)).thenReturn(Optional.of(selvi));
            quantities.put(1L, new BigDecimal("11"));

            service.changeQuantity(1L, change("-2"));

            verify(alertNotifier).onStockStatusChanged(eq(selvi), argThat(q -> q.compareTo(new BigDecimal("9")) == 0),
                    eq(StockStatus.YETERLI), eq(StockStatus.KRITIK));
        }

        @Test
        void hataliIslemdeBildirimTetiklenmez() {
            when(productTypeRepository.findNotDeletedByIdForUpdate(1L))
                    .thenReturn(Optional.of(product(1L, "Selvi", 5L, 10, true)));
            quantities.put(1L, new BigDecimal("1"));

            assertThatThrownBy(() -> service.changeQuantity(1L, change("-5"))).isInstanceOf(BadRequestException.class);
            verifyNoInteractions(alertNotifier);
        }

        @Test
        void stokEksiyeDusemez() {
            when(productTypeRepository.findNotDeletedByIdForUpdate(1L))
                    .thenReturn(Optional.of(product(1L, "Selvi", 5L, 10, true)));
            quantities.put(1L, new BigDecimal("3"));

            assertThatThrownBy(() -> service.changeQuantity(1L, change("-4")))
                    .isInstanceOf(BadRequestException.class)
                    .hasMessageContaining("Yetersiz stok");
            verify(movementRepository, never()).save(any());
        }

        @Test
        void sifirMiktarReddedilir() {
            assertThatThrownBy(() -> service.changeQuantity(1L, change("0")))
                    .isInstanceOf(BadRequestException.class);
            verify(movementRepository, never()).save(any());
        }

        @Test
        void pasifStokDegistirilemez() {
            when(productTypeRepository.findNotDeletedByIdForUpdate(1L))
                    .thenReturn(Optional.of(product(1L, "Selvi", 5L, 10, false)));

            assertThatThrownBy(() -> service.changeQuantity(1L, change("1")))
                    .isInstanceOf(BadRequestException.class);
            verify(movementRepository, never()).save(any());
        }

        @Test
        void olmayanStok404() {
            when(productTypeRepository.findNotDeletedByIdForUpdate(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.changeQuantity(99L, change("1")))
                    .isInstanceOf(ResourceNotFoundException.class);
        }
    }

    // ------------------------------------------------------------------ ekleme

    @Nested
    class Create {
        @Test
        void varsayilanlarUygulanirVeBaslangicStoguGirisOlarakKaydedilir() {
            givenCategory(5L, "Ağaçlar", true);
            when(productTypeRepository.searchByCategoryAndNamePattern(eq(5L), anyString())).thenReturn(List.of());

            StockRequestDto req = request("  Zeytin   Ağacı ", 5L, null, new BigDecimal("120"));
            quantities.put(100L, new BigDecimal("120"));
            StockResponseDto dto = service.create(req);

            assertThat(dto.getName()).isEqualTo("Zeytin Ağacı");
            assertThat(dto.getMinStockLevel()).isEqualTo(DEFAULT_CRITICAL_LEVEL);
            assertThat(dto.getUnitId()).isEqualTo(DEFAULT_UNIT_ID);
            assertThat(dto.getCategoryName()).isEqualTo("Ağaçlar");
            assertThat(dto.getQuantity()).isEqualByComparingTo("120");
            assertThat(dto.getStatus()).isEqualTo(StockStatus.YETERLI);

            StockMovementEntity m = capturedMovement();
            assertThat(m.getMovementType()).isEqualTo(StockMovementType.IN);
            assertThat(m.getQuantity()).isEqualByComparingTo("120");
        }

        @Test
        void miktarVerilmezseHareketOlusmaz() {
            givenCategory(5L, "Ağaçlar", true);
            when(productTypeRepository.searchByCategoryAndNamePattern(eq(5L), anyString())).thenReturn(List.of());

            StockResponseDto dto = service.create(request("Defne", 5L, 20, null));

            assertThat(dto.getStatus()).isEqualTo(StockStatus.STOKTA_YOK);
            verify(movementRepository, never()).save(any());
            verify(alertNotifier).onStockStatusChanged(any(), argThat(q -> q.signum() == 0),
                    isNull(), eq(StockStatus.STOKTA_YOK));
        }

        @Test
        void ayniKategorideAyniAdTurkceKarakterDuyarsizEngellenir() {
            givenCategory(5L, "Ağaçlar", true);
            when(productTypeRepository.searchByCategoryAndNamePattern(eq(5L), anyString()))
                    .thenReturn(List.of(product(1L, "Selvi", 5L, 10, true)));

            assertThatThrownBy(() -> service.create(request("SELVİ", 5L, null, null)))
                    .isInstanceOf(ConflictException.class);
            verify(productTypeRepository, never()).save(any());
        }

        @Test
        void pasifKategoriyeUrunEklenemez() {
            givenCategory(5L, "Ağaçlar", false);

            assertThatThrownBy(() -> service.create(request("Selvi", 5L, null, null)))
                    .isInstanceOf(BadRequestException.class);
            verify(productTypeRepository, never()).save(any());
        }

        @Test
        void olmayanKategoriyeUrunEklenemez() {
            when(categoryRepository.findNotDeletedById(77L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.create(request("Selvi", 77L, null, null)))
                    .isInstanceOf(BadRequestException.class);
        }
    }

    // ------------------------------------------------------------------ güncelleme

    @Nested
    class Update {
        @Test
        void hedefMiktarFarkiDuzeltmeHareketiOlarakKaydedilir() {
            ProductEntity selvi = product(1L, "Selvi", 5L, 10, true);
            when(productTypeRepository.findNotDeletedByIdForUpdate(1L)).thenReturn(Optional.of(selvi));
            when(productTypeRepository.searchByCategoryAndNamePattern(eq(5L), anyString())).thenReturn(List.of(selvi));
            quantities.put(1L, new BigDecimal("8"));

            service.update(1L, request("Selvi", 5L, 10, new BigDecimal("5")));

            StockMovementEntity m = capturedMovement();
            assertThat(m.getMovementType()).isEqualTo(StockMovementType.ADJUSTMENT);
            assertThat(m.getQuantity()).isEqualByComparingTo("-3");
            verify(alertNotifier).onStockStatusChanged(eq(selvi), argThat(q -> q.compareTo(new BigDecimal("5")) == 0),
                    eq(StockStatus.KRITIK), eq(StockStatus.KRITIK));
        }

        @Test
        void kritikSeviyeYukselinceDurumKotulesirseBildirimTetiklenir() {
            ProductEntity defne = product(1L, "Defne", 5L, 10, true);
            when(productTypeRepository.findNotDeletedByIdForUpdate(1L)).thenReturn(Optional.of(defne));
            when(productTypeRepository.searchByCategoryAndNamePattern(eq(5L), anyString())).thenReturn(List.of(defne));
            quantities.put(1L, new BigDecimal("15"));

            service.update(1L, request("Defne", 5L, 20, null));

            verify(alertNotifier).onStockStatusChanged(eq(defne), any(), eq(StockStatus.YETERLI), eq(StockStatus.KRITIK));
        }

        @Test
        void urunKendiAdiylaGuncellenebilir() {
            ProductEntity selvi = product(1L, "Selvi", 5L, 10, true);
            when(productTypeRepository.findNotDeletedByIdForUpdate(1L)).thenReturn(Optional.of(selvi));
            when(productTypeRepository.searchByCategoryAndNamePattern(eq(5L), anyString())).thenReturn(List.of(selvi));

            StockResponseDto dto = service.update(1L, request("selvi", 5L, 15, null));

            assertThat(dto.getName()).isEqualTo("selvi");
            assertThat(dto.getMinStockLevel()).isEqualTo(15);
            verify(movementRepository, never()).save(any());
        }

        @Test
        void baskaKategoriyeTasirkenOradakiAyniAdEngellenir() {
            ProductEntity selvi = product(1L, "Selvi", 5L, 10, true);
            when(productTypeRepository.findNotDeletedByIdForUpdate(1L)).thenReturn(Optional.of(selvi));
            givenCategory(6L, "Çalılar", true);
            when(productTypeRepository.searchByCategoryAndNamePattern(eq(6L), anyString()))
                    .thenReturn(List.of(product(2L, "Selvi", 6L, 10, true)));

            assertThatThrownBy(() -> service.update(1L, request("Selvi", 6L, null, null)))
                    .isInstanceOf(ConflictException.class);
            verify(productTypeRepository, never()).save(any());
        }
    }

    // ------------------------------------------------------------------ listeleme

    @Nested
    class ListStocks {
        @BeforeEach
        void data() {
            categories.add(category(5L, "Ağaçlar", true));
            // lenient: bazı testler (ör. geçersiz status) sorguya hiç ulaşmadan hata fırlatır
            lenient().when(productTypeRepository.searchByNamePattern(anyString())).thenReturn(List.of(
                    product(1L, "Zeytin Ağacı", 5L, 10, true),
                    product(2L, "Selvi", 5L, 10, true),
                    product(3L, "Ağaç Kazığı", 5L, 10, false)));
            quantities.put(1L, new BigDecimal("120"));
            quantities.put(2L, new BigDecimal("3"));
        }

        @Test
        void turkceKarakterDuyarsizArama() {
            assertThat(service.list("agac", null, null, null))
                    .extracting(StockResponseDto::getName)
                    .containsExactly("Zeytin Ağacı", "Ağaç Kazığı");
        }

        @Test
        void aktifFiltresi() {
            assertThat(service.list("agac", null, null, true))
                    .extracting(StockResponseDto::getName)
                    .containsExactly("Zeytin Ağacı");
        }

        @Test
        void durumFiltresi() {
            assertThat(service.list(null, null, StockStatus.KRITIK, null))
                    .extracting(StockResponseDto::getName)
                    .containsExactly("Selvi");
        }

        @Test
        void kritikListesiPasifVeYeterliUrunleriIcermez() {
            assertThat(service.listCritical(null, null, null))
                    .extracting(StockResponseDto::getName)
                    .containsExactly("Selvi");
        }

        @Test
        void stoktaOlmayanlarAyriListelenir() {
            quantities.put(1L, BigDecimal.ZERO);
            assertThat(service.listCritical(null, null, StockStatus.STOKTA_YOK))
                    .extracting(StockResponseDto::getName)
                    .containsExactly("Zeytin Ağacı");
            assertThat(service.listCritical(null, null, StockStatus.KRITIK))
                    .extracting(StockResponseDto::getName)
                    .containsExactly("Selvi");
        }

        @Test
        void kritikListesindeAramaVeEnAcilOnce() {
            quantities.put(1L, new BigDecimal("1"));   // 1/10 -> daha acil
            assertThat(service.listCritical(null, null, null))
                    .extracting(StockResponseDto::getName)
                    .containsExactly("Zeytin Ağacı", "Selvi");
            assertThat(service.listCritical("SELVİ", null, null))
                    .extracting(StockResponseDto::getName)
                    .containsExactly("Selvi");
        }

        @Test
        void kritikListesindeYeterliDurumuGecersiz() {
            assertThatThrownBy(() -> service.listCritical(null, null, StockStatus.YETERLI))
                    .isInstanceOf(BadRequestException.class);
        }

        @Test
        void ozetSayilari() {
            quantities.put(1L, BigDecimal.ZERO);
            CriticalStockSummaryDto summary = service.criticalSummary();
            assertThat(summary.getCriticalCount()).isEqualTo(1);
            assertThat(summary.getOutOfStockCount()).isEqualTo(1);
            assertThat(summary.getTotalAlertCount()).isEqualTo(2);
        }
    }

    // ------------------------------------------------------------------ yardımcılar

    private StockMovementEntity capturedMovement() {
        ArgumentCaptor<StockMovementEntity> captor = ArgumentCaptor.forClass(StockMovementEntity.class);
        verify(movementRepository).save(captor.capture());
        return captor.getValue();
    }

    private void givenCategory(Long id, String name, boolean active) {
        ProductCategoryEntity c = category(id, name, active);
        categories.add(c);
        when(categoryRepository.findNotDeletedById(id)).thenReturn(Optional.of(c));
    }

    static ProductCategoryEntity category(Long id, String name, boolean active) {
        ProductCategoryEntity c = new ProductCategoryEntity();
        c.setId(id);
        c.setName(name);
        c.setIsActive(active);
        c.setIsDeleted(false);
        return c;
    }

    static ProductEntity product(Long id, String name, Long categoryId, int min, boolean active) {
        ProductEntity p = new ProductEntity();
        p.setId(id);
        p.setName(name);
        ProductCategoryEntity cat = new ProductCategoryEntity();
        cat.setId(categoryId);
        p.setCategory(cat);
        p.setUnitId(DEFAULT_UNIT_ID);
        p.setMinStockLevel(min);
        p.setIsActive(active);
        p.setIsDeleted(false);
        return p;
    }

    private static StockRequestDto request(String name, Long categoryId, Integer min, BigDecimal quantity) {
        StockRequestDto r = new StockRequestDto();
        r.setName(name);
        r.setCategoryId(categoryId);
        r.setMinStockLevel(min);
        r.setQuantity(quantity);
        return r;
    }

    private static StockQuantityChangeDto change(String amount) {
        return new StockQuantityChangeDto(new BigDecimal(amount), null, null, null);
    }

    private static StockMovementRepository.StockQuantityView view(Long id, BigDecimal qty) {
        return new StockMovementRepository.StockQuantityView() {
            public Long getProductTypeId() { return id; }
            public BigDecimal getQuantity() { return qty; }
        };
    }
}
