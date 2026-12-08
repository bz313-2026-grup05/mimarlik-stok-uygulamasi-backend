package com.peyzaj.peyzajtakipserver.service.Impl;

import com.peyzaj.peyzajtakipserver.Dtos.StockNotificationResponseDto;
import com.peyzaj.peyzajtakipserver.Dtos.StockResponseDto;
import com.peyzaj.peyzajtakipserver.entity.NotificationEntity;
import com.peyzaj.peyzajtakipserver.entity.User;
import com.peyzaj.peyzajtakipserver.enums.NotificationType;
import com.peyzaj.peyzajtakipserver.enums.Role;
import com.peyzaj.peyzajtakipserver.enums.StockStatus;
import com.peyzaj.peyzajtakipserver.exception.BadRequestException;
import com.peyzaj.peyzajtakipserver.exception.ResourceNotFoundException;
import com.peyzaj.peyzajtakipserver.repository.StockNotificationRepository;
import com.peyzaj.peyzajtakipserver.service.StockService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StockNotificationServiceImplTest {

    private static final long USER_ID = 1L;
    private static final NotificationType TYPE = NotificationType.STOCK_LOW;

    @Mock
    private StockNotificationRepository notificationRepository;
    @Mock
    private StockService stockService;

    private StockNotificationServiceImpl service;

    /** Ürün id -> güncel stok (silinmiş ürünler bu haritada yoktur). */
    private Map<Long, StockResponseDto> stocks;

    @BeforeEach
    void setUp() {
        service = new StockNotificationServiceImpl(notificationRepository, stockService);
        loginAs(USER_ID);

        stocks = List.of(
                stock(10L, "Selvi", 5L, "Ağaçlar", "3", 10),
                stock(11L, "Şimşir", 6L, "Çalılar", "0", 20),
                stock(12L, "Defne", 6L, "Çalılar", "140", 10)   // stok yenilenmiş -> resolved
        ).stream().collect(Collectors.toMap(StockResponseDto::getId, Function.identity()));

        lenient().when(stockService.findByIds(anyCollection())).thenAnswer(inv -> {
            Collection<Long> ids = inv.getArgument(0);
            return stocks.entrySet().stream().filter(e -> ids.contains(e.getKey()))
                    .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
        });
        lenient().when(notificationRepository.findByUser(USER_ID, TYPE)).thenReturn(List.of(
                notification(100L, 10L, false, LocalDateTime.of(2026, 12, 1, 9, 0)),
                notification(101L, 11L, true, LocalDateTime.of(2026, 12, 3, 9, 0)),
                notification(102L, 12L, false, LocalDateTime.of(2026, 12, 2, 9, 0)),
                notification(103L, 99L, false, LocalDateTime.of(2026, 12, 4, 9, 0))  // ürün silinmiş
        ));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void varsayilanSiralamaEnYeniOnceVeSilinenUrunGizlenir() {
        assertThat(service.list(null, null, null, null))
                .extracting(StockNotificationResponseDto::getId)
                .containsExactly(101L, 102L, 100L);
    }

    @Test
    void eskidenYeniyeSiralama() {
        assertThat(service.list(null, null, null, "ASC"))
                .extracting(StockNotificationResponseDto::getId)
                .containsExactly(100L, 102L, 101L);
    }

    @Test
    void gecersizSiralama400() {
        assertThatThrownBy(() -> service.list(null, null, null, "tarih")).isInstanceOf(BadRequestException.class);
    }

    @Test
    void okunmamisKategoriVeAdFiltreleri() {
        assertThat(service.list(true, null, null, null)).extracting(StockNotificationResponseDto::getId)
                .containsExactly(102L, 100L);
        assertThat(service.list(null, 6L, null, null)).extracting(StockNotificationResponseDto::getId)
                .containsExactly(101L, 102L);
        assertThat(service.list(null, null, "simsir", null)).extracting(StockNotificationResponseDto::getId)
                .containsExactly(101L);
    }

    @Test
    void detayGuncelStokBilgisiniVeCozulduBilgisiniIcerir() {
        when(notificationRepository.findOwned(100L, USER_ID, TYPE))
                .thenReturn(Optional.of(notification(100L, 10L, false, LocalDateTime.now())));
        when(notificationRepository.findOwned(102L, USER_ID, TYPE))
                .thenReturn(Optional.of(notification(102L, 12L, false, LocalDateTime.now())));

        StockNotificationResponseDto kritik = service.getById(100L);
        assertThat(kritik.getProductName()).isEqualTo("Selvi");
        assertThat(kritik.getCategoryName()).isEqualTo("Ağaçlar");
        assertThat(kritik.getCurrentQuantity()).isEqualByComparingTo("3");
        assertThat(kritik.getMinStockLevel()).isEqualTo(10);
        assertThat(kritik.getCurrentStatus()).isEqualTo(StockStatus.KRITIK);
        assertThat(kritik.isResolved()).isFalse();

        assertThat(service.getById(102L).isResolved()).isTrue();
    }

    @Test
    void baskaKullanicininBildirimi404() {
        when(notificationRepository.findOwned(500L, USER_ID, TYPE)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getById(500L)).isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> service.markAsRead(500L)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void silinenUrununBildirimi404() {
        when(notificationRepository.findOwned(103L, USER_ID, TYPE))
                .thenReturn(Optional.of(notification(103L, 99L, false, LocalDateTime.now())));

        assertThatThrownBy(() -> service.getById(103L)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void okunduVeOkunmadiIsaretleme() {
        NotificationEntity n = notification(100L, 10L, false, LocalDateTime.now());
        when(notificationRepository.findOwned(100L, USER_ID, TYPE)).thenReturn(Optional.of(n));

        StockNotificationResponseDto read = service.markAsRead(100L);
        assertThat(read.getIsRead()).isTrue();
        assertThat(read.getReadDateTime()).isNotNull();

        StockNotificationResponseDto unread = service.markAsUnread(100L);
        assertThat(unread.getIsRead()).isFalse();
        assertThat(unread.getReadDateTime()).isNull();
        verify(notificationRepository, org.mockito.Mockito.times(2)).save(n);
    }

    @Test
    void zatenOkunmusBildirimTekrarKaydedilmez() {
        NotificationEntity n = notification(101L, 11L, true, LocalDateTime.now());
        when(notificationRepository.findOwned(101L, USER_ID, TYPE)).thenReturn(Optional.of(n));

        service.markAsRead(101L);

        verify(notificationRepository, never()).save(any());
    }

    @Test
    void tumunuOkunduYap() {
        assertThat(service.markAllAsRead()).isEqualTo(3);
    }

    @Test
    void okunmamisSayisi() {
        when(notificationRepository.countUnread(USER_ID, TYPE)).thenReturn(2L);
        assertThat(service.countUnread()).isEqualTo(2L);
    }

    @Test
    void oturumYoksa401() {
        SecurityContextHolder.clearContext();
        assertThatThrownBy(() -> service.countUnread()).isInstanceOf(AuthenticationException.class);
        assertThatThrownBy(() -> service.list(null, null, null, null)).isInstanceOf(AuthenticationException.class);
    }

    // ------------------------------------------------------------------ yardımcılar

    private static void loginAs(long userId) {
        User user = new User();
        user.setId(userId);
        user.setEmail("test@example.com");
        user.setRole(Role.STAFF);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities()));
    }

    private static NotificationEntity notification(Long id, Long productId, boolean read, LocalDateTime createdAt) {
        NotificationEntity n = new NotificationEntity();
        n.setId(id);
        n.setUserId(USER_ID);
        n.setType(TYPE);
        n.setTitle(StockAlertNotifier.TITLE_CRITICAL);
        n.setMessage("mesaj");
        n.setProductTypeId(productId);
        n.setIsRead(read);
        n.setReadDateTime(read ? createdAt : null);
        n.setInsertDateTime(createdAt);
        n.setIsDeleted(false);
        return n;
    }

    private static StockResponseDto stock(Long id, String name, Long categoryId, String categoryName,
                                          String qty, int min) {
        BigDecimal quantity = new BigDecimal(qty);
        StockStatus status = StockStatus.of(quantity, min);
        return StockResponseDto.builder()
                .id(id).name(name).categoryId(categoryId).categoryName(categoryName)
                .quantity(quantity).minStockLevel(min).status(status).statusLabel(status.getLabel())
                .isActive(true).build();
    }
}
