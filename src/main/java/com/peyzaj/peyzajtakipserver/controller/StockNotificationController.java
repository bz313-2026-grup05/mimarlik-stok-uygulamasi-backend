package com.peyzaj.peyzajtakipserver.controller;

import com.peyzaj.peyzajtakipserver.Dtos.StockNotificationResponseDto;
import com.peyzaj.peyzajtakipserver.service.StockNotificationService;
import jakarta.validation.constraints.Positive;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

/**
 * Oturum açmış kullanıcının kritik stok bildirimleri. Bildirimler stok işlemleri (ekleme, güncelleme, +/-)
 * sırasında ürün kritik seviyeye düştüğünde veya tükendiğinde otomatik oluşur; elle oluşturma endpoint'i yoktur.
 */
@RestController
@RequestMapping("/api/stock-notifications")
@Validated
public class StockNotificationController {

    private final StockNotificationService notificationService;

    public StockNotificationController(StockNotificationService notificationService) {
        this.notificationService = notificationService;
    }

    /** GET /api/stock-notifications?unreadOnly=true&categoryId=1&name=selvi&sort=desc */
    @GetMapping
    public ResponseEntity<List<StockNotificationResponseDto>> list(
            @RequestParam(required = false) Boolean unreadOnly,
            @RequestParam(required = false) @Positive Long categoryId,
            @RequestParam(required = false) String name,
            @RequestParam(required = false, defaultValue = "desc") String sort,
            @RequestParam(required = false) @Positive Integer limit) {
        List<StockNotificationResponseDto> all = notificationService.list(unreadOnly, categoryId, name, sort);
        // limit: listenin ilk N kaydı ve tüm okunmamışlar
        return ResponseEntity.ok(limit == null ? all : IntStream.range(0, all.size())
                .filter(i -> i < limit || !Boolean.TRUE.equals(all.get(i).getIsRead()))
                .mapToObj(all::get).toList());
    }

    /** Okunmamış bildirim sayısı (ekrandaki "Bildirim (2)" rozeti). */
    @GetMapping("/unread-count")
    public ResponseEntity<Map<String, Long>> unreadCount() {
        return ResponseEntity.ok(Map.of("unreadCount", notificationService.countUnread()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<StockNotificationResponseDto> getById(@PathVariable @Positive Long id) {
        return ResponseEntity.ok(notificationService.getById(id));
    }

    @PatchMapping("/{id}/read")
    public ResponseEntity<StockNotificationResponseDto> markAsRead(@PathVariable @Positive Long id) {
        return ResponseEntity.ok(notificationService.markAsRead(id));
    }

    @PatchMapping("/{id}/unread")
    public ResponseEntity<StockNotificationResponseDto> markAsUnread(@PathVariable @Positive Long id) {
        return ResponseEntity.ok(notificationService.markAsUnread(id));
    }

    @PatchMapping("/read-all")
    public ResponseEntity<Map<String, Integer>> markAllAsRead() {
        return ResponseEntity.ok(Map.of("updatedCount", notificationService.markAllAsRead()));
    }
}
