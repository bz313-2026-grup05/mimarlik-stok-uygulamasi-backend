package com.peyzaj.peyzajtakipserver.service.Impl;

import com.peyzaj.peyzajtakipserver.Dtos.CategoryRequestDto;
import com.peyzaj.peyzajtakipserver.Dtos.CategoryResponseDto;
import com.peyzaj.peyzajtakipserver.entity.ProductCategoryEntity;
import com.peyzaj.peyzajtakipserver.exception.BadRequestException;
import com.peyzaj.peyzajtakipserver.exception.ConflictException;
import com.peyzaj.peyzajtakipserver.exception.ResourceNotFoundException;
import com.peyzaj.peyzajtakipserver.repository.CategoryTypeRepository;
import com.peyzaj.peyzajtakipserver.repository.ProductTypeRepository;
import com.peyzaj.peyzajtakipserver.service.StockService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static com.peyzaj.peyzajtakipserver.service.Impl.StockServiceImplTest.category;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Kategori servis kuralları; veritabanı yerine Mockito ile sahte repository kullanılır. */
@ExtendWith(MockitoExtension.class)
class CategoryServiceImplTest {

    @Mock
    private CategoryTypeRepository categoryRepository;
    @Mock
    private ProductTypeRepository productTypeRepository;
    @Mock
    private StockService stockService;

    private CategoryServiceImpl service;

    private ProductCategoryEntity agaclar;
    private ProductCategoryEntity calilar;
    private ProductCategoryEntity eski;

    @BeforeEach
    void setUp() {
        service = new CategoryServiceImpl(categoryRepository, productTypeRepository, stockService);
        agaclar = category(1L, "Ağaçlar", true);
        calilar = category(2L, "Çalılar", true);
        eski = category(3L, "Eski Ağaç Türleri", false);

        lenient().when(categoryRepository.findAllNotDeleted()).thenReturn(List.of(agaclar, calilar, eski));
        lenient().when(categoryRepository.findNotDeletedById(1L)).thenReturn(Optional.of(agaclar));
        lenient().when(categoryRepository.save(any(ProductCategoryEntity.class))).thenAnswer(inv -> {
            ProductCategoryEntity c = inv.getArgument(0);
            if (c.getId() == null) {
                c.setId(50L);
            }
            return c;
        });
    }

    @Test
    void yeniKategoriEklenir() {
        CategoryResponseDto dto = service.create(new CategoryRequestDto("  Döşeme   Taşları ", "açıklama", null));

        assertThat(dto.getId()).isEqualTo(50L);
        assertThat(dto.getName()).isEqualTo("Döşeme Taşları");
        assertThat(dto.getIsActive()).isTrue();
    }

    @Test
    void ayniAdTurkceKarakterVeHarfDuyarsizEngellenir() {
        assertThatThrownBy(() -> service.create(new CategoryRequestDto("AGACLAR", null, null)))
                .isInstanceOf(ConflictException.class);
        verify(categoryRepository, never()).save(any());
    }

    @Test
    void bosAdEngellenir() {
        assertThatThrownBy(() -> service.create(new CategoryRequestDto("   ", null, null)))
                .isInstanceOf(BadRequestException.class);
        verify(categoryRepository, never()).save(any());
    }

    @Test
    void kategoriKendiAdiylaGuncellenebilir() {
        when(productTypeRepository.countNotDeletedByCategoryId(1L)).thenReturn(4L);

        CategoryResponseDto dto = service.update(1L, new CategoryRequestDto("ağaçlar", "yeni", null));

        assertThat(dto.getName()).isEqualTo("ağaçlar");
        assertThat(dto.getStockCount()).isEqualTo(4L);
    }

    @Test
    void baskaKategorininAdinaGuncellenemez() {
        assertThatThrownBy(() -> service.update(1L, new CategoryRequestDto("calilar", null, null)))
                .isInstanceOf(ConflictException.class);
        verify(categoryRepository, never()).save(any());
    }

    @Test
    void urunuOlanKategoriPasifeAlinamaz() {
        when(productTypeRepository.countNotDeletedByCategoryId(1L)).thenReturn(3L);

        assertThatThrownBy(() -> service.update(1L, new CategoryRequestDto("Ağaçlar", null, false)))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("3 stok");
        verify(categoryRepository, never()).save(any());
    }

    @Test
    void urunuOlmayanKategoriPasifeAlinabilir() {
        when(productTypeRepository.countNotDeletedByCategoryId(1L)).thenReturn(0L);

        CategoryResponseDto dto = service.update(1L, new CategoryRequestDto("Ağaçlar", null, false));

        assertThat(dto.getIsActive()).isFalse();
    }

    @Test
    void urunuOlanKategoriSilinemez() {
        when(productTypeRepository.countNotDeletedByCategoryId(1L)).thenReturn(2L);

        assertThatThrownBy(() -> service.delete(1L)).isInstanceOf(ConflictException.class);
        verify(categoryRepository, never()).save(any());
        assertThat(agaclar.getIsDeleted()).isFalse();
    }

    @Test
    void urunuOlmayanKategoriSilinmisOlarakIsaretlenir() {
        when(productTypeRepository.countNotDeletedByCategoryId(1L)).thenReturn(0L);

        service.delete(1L);

        assertThat(agaclar.getIsDeleted()).isTrue();
        assertThat(agaclar.getIsActive()).isFalse();
        verify(categoryRepository).save(agaclar);
    }

    @Test
    void olmayanKategori404() {
        when(categoryRepository.findNotDeletedById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getById(99L)).isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> service.listStocks(99L)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void listelemeTurkceAramaVeAktifFiltresi() {
        when(productTypeRepository.countNotDeletedGroupedByCategory()).thenReturn(List.of());

        assertThat(service.list("agac", null)).extracting(CategoryResponseDto::getName)
                .containsExactly("Ağaçlar", "Eski Ağaç Türleri");
        assertThat(service.list("agac", true)).extracting(CategoryResponseDto::getName)
                .containsExactly("Ağaçlar");
        assertThat(service.list(null, false)).extracting(CategoryResponseDto::getName)
                .containsExactly("Eski Ağaç Türleri");
    }
}
