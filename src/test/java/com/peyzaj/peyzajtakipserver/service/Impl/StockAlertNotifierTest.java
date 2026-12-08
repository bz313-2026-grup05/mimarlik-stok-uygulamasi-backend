package com.peyzaj.peyzajtakipserver.service.Impl;

import com.peyzaj.peyzajtakipserver.entity.NotificationEntity;
import com.peyzaj.peyzajtakipserver.entity.ProductTypeEntity;
import com.peyzaj.peyzajtakipserver.enums.NotificationType;
import com.peyzaj.peyzajtakipserver.enums.StockStatus;
import com.peyzaj.peyzajtakipserver.repository.CategoryTypeRepository;
import com.peyzaj.peyzajtakipserver.repository.StockNotificationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static com.peyzaj.peyzajtakipserver.service.Impl.StockServiceImplTest.category;
import static com.peyzaj.peyzajtakipserver.service.Impl.StockServiceImplTest.product;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StockAlertNotifierTest {

    @Mock
    private StockNotificationRepository notificationRepository;
    @Mock
    private CategoryTypeRepository categoryRepository;

    private StockAlertNotifier notifier;
    private ProductTypeEntity selvi;

    @BeforeEach
    void setUp() {
        notifier = new StockAlertNotifier(notificationRepository, categoryRepository);
        selvi = product(7L, "Selvi", 5L, 10, true);
        lenient().when(categoryRepository.findById(5L)).thenReturn(Optional.of(category(5L, "Ağaçlar", true)));
        lenient().when(notificationRepository.findAllUserIds()).thenReturn(List.of(1L, 2L));
        lenient().when(notificationRepository.findUserIdsWithUnread(any(), any(), any())).thenReturn(List.of());
    }

    @ParameterizedTest(name = "{0} -> {1} : bildirim = {2}")
    @CsvSource({
            "YETERLI,    KRITIK,     true",
            "YETERLI,    STOKTA_YOK, true",
            "KRITIK,     STOKTA_YOK, true",
            "KRITIK,     KRITIK,     false",
            "STOKTA_YOK, STOKTA_YOK, false",
            "STOKTA_YOK, KRITIK,     false",
            "KRITIK,     YETERLI,    false",
            "YETERLI,    YETERLI,    false"
    })
    void yalnizDurumKotulesinceBildirimOlusur(StockStatus before, StockStatus after, boolean expected) {
        assertThat(StockAlertNotifier.shouldNotify(selvi, before, after)).isEqualTo(expected);
    }

    @Test
    void yeniUrunKritikseBildirimOlusur() {
        assertThat(StockAlertNotifier.shouldNotify(selvi, null, StockStatus.KRITIK)).isTrue();
        assertThat(StockAlertNotifier.shouldNotify(selvi, null, StockStatus.YETERLI)).isFalse();
    }

    @Test
    void pasifUrunIcinBildirimOlusmaz() {
        ProductTypeEntity pasif = product(8L, "Defne", 5L, 10, false);
        assertThat(notifier.onStockStatusChanged(pasif, BigDecimal.ONE, StockStatus.YETERLI, StockStatus.KRITIK)).isZero();
        verifyNoInteractions(notificationRepository);
    }

    @Test
    @SuppressWarnings("unchecked")
    void herKullaniciyaBirBildirimOlusturulur() {
        int created = notifier.onStockStatusChanged(selvi, new BigDecimal("3.0000"), StockStatus.YETERLI, StockStatus.KRITIK);

        assertThat(created).isEqualTo(2);
        ArgumentCaptor<List<NotificationEntity>> captor = ArgumentCaptor.forClass(List.class);
        verify(notificationRepository).saveAll(captor.capture());
        assertThat(captor.getValue()).extracting(NotificationEntity::getUserId).containsExactlyInAnyOrder(1L, 2L);
        NotificationEntity n = captor.getValue().get(0);
        assertThat(n.getType()).isEqualTo(NotificationType.STOCK_LOW);
        assertThat(n.getTitle()).isEqualTo(StockAlertNotifier.TITLE_CRITICAL);
        assertThat(n.getProductTypeId()).isEqualTo(7L);
        assertThat(n.getIsRead()).isFalse();
        assertThat(n.getMessage()).isEqualTo("Selvi (Ağaçlar) kritik seviyede: 3 / 10 kaldı.");
    }

    @Test
    @SuppressWarnings("unchecked")
    void stokTukenmeMesaji() {
        notifier.onStockStatusChanged(selvi, BigDecimal.ZERO, StockStatus.KRITIK, StockStatus.STOKTA_YOK);

        ArgumentCaptor<List<NotificationEntity>> captor = ArgumentCaptor.forClass(List.class);
        verify(notificationRepository).saveAll(captor.capture());
        assertThat(captor.getValue().get(0).getTitle()).isEqualTo(StockAlertNotifier.TITLE_OUT_OF_STOCK);
        assertThat(captor.getValue().get(0).getMessage()).isEqualTo("Selvi (Ağaçlar) stokta kalmadı. Kritik seviye: 10.");
    }

    @Test
    @SuppressWarnings("unchecked")
    void okunmamisAyniBildirimiOlanKullaniciyaTekrarGonderilmez() {
        when(notificationRepository.findUserIdsWithUnread(NotificationType.STOCK_LOW, 7L, StockAlertNotifier.TITLE_CRITICAL))
                .thenReturn(List.of(1L));

        int created = notifier.onStockStatusChanged(selvi, BigDecimal.ONE, StockStatus.YETERLI, StockStatus.KRITIK);

        assertThat(created).isEqualTo(1);
        ArgumentCaptor<List<NotificationEntity>> captor = ArgumentCaptor.forClass(List.class);
        verify(notificationRepository).saveAll(captor.capture());
        assertThat(captor.getValue()).extracting(NotificationEntity::getUserId).containsExactly(2L);
    }

    @Test
    void herkesinOkunmamisBildirimiVarsaHicOlusmaz() {
        when(notificationRepository.findUserIdsWithUnread(any(), eq(7L), any())).thenReturn(List.of(1L, 2L));

        assertThat(notifier.onStockStatusChanged(selvi, BigDecimal.ONE, StockStatus.YETERLI, StockStatus.KRITIK)).isZero();
        verify(notificationRepository, never()).saveAll(anyList());
    }

    @Test
    void kullaniciYoksaBildirimOlusmaz() {
        when(notificationRepository.findAllUserIds()).thenReturn(List.of());

        assertThat(notifier.onStockStatusChanged(selvi, BigDecimal.ONE, StockStatus.YETERLI, StockStatus.KRITIK)).isZero();
        verify(notificationRepository, never()).saveAll(anyList());
    }
}
