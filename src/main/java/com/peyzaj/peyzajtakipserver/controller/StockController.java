package com.peyzaj.peyzajtakipserver.controller;

import com.peyzaj.peyzajtakipserver.Dtos.CriticalStockSummaryDto;
import com.peyzaj.peyzajtakipserver.Dtos.StockMovementResponseDto;
import com.peyzaj.peyzajtakipserver.Dtos.StockQuantityChangeDto;
import com.peyzaj.peyzajtakipserver.Dtos.StockRequestDto;
import com.peyzaj.peyzajtakipserver.Dtos.StockResponseDto;
import com.peyzaj.peyzajtakipserver.enums.StockStatus;
import com.peyzaj.peyzajtakipserver.service.StockService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/stocks")
@Validated
public class StockController {

    private final StockService stockService;

    public StockController(StockService stockService) {
        this.stockService = stockService;
    }

    /**
     * GET /api/stocks?name=selvi&categoryId=1&status=KRITIK&active=true
     * Tüm parametreler opsiyoneldir: ada göre arama (Türkçe karakter duyarsız), kategori filtresi
     * ("Tümü" = categoryId gönderilmez), durum filtresi, aktiflik filtresi (gönderilmezse hepsi).
     */
    @GetMapping
    public ResponseEntity<List<StockResponseDto>> list(@RequestParam(required = false) String name,
                                                       @RequestParam(required = false) @Positive Long categoryId,
                                                       @RequestParam(required = false) StockStatus status,
                                                       @RequestParam(required = false) Boolean active) {
        return ResponseEntity.ok(stockService.list(name, categoryId, status, active));
    }

    /**
     * Kritik stok uyarıları: kritik seviyede ve/veya stokta olmayan aktif ürünler, en acil olan önce.
     * GET /api/stocks/critical?status=KRITIK&categoryId=1&name=selvi  (status: KRITIK | STOKTA_YOK, opsiyonel)
     */
    @GetMapping("/critical")
    public ResponseEntity<List<StockResponseDto>> listCritical(@RequestParam(required = false) String name,
                                                               @RequestParam(required = false) @Positive Long categoryId,
                                                               @RequestParam(required = false) StockStatus status) {
        return ResponseEntity.ok(stockService.listCritical(name, categoryId, status));
    }

    /** Stokta olmayan aktif ürünler. */
    @GetMapping("/out-of-stock")
    public ResponseEntity<List<StockResponseDto>> listOutOfStock(@RequestParam(required = false) String name,
                                                                 @RequestParam(required = false) @Positive Long categoryId) {
        return ResponseEntity.ok(stockService.listCritical(name, categoryId, StockStatus.STOKTA_YOK));
    }

    /** Kritik / stokta yok sayıları. */
    @GetMapping("/critical/summary")
    public ResponseEntity<CriticalStockSummaryDto> criticalSummary() {
        return ResponseEntity.ok(stockService.criticalSummary());
    }

    @GetMapping("/{id}")
    public ResponseEntity<StockResponseDto> getById(@PathVariable @Positive Long id) {
        return ResponseEntity.ok(stockService.getById(id));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<StockResponseDto> create(@Valid @RequestBody StockRequestDto request) {
        StockResponseDto created = stockService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.getId()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<StockResponseDto> update(@PathVariable @Positive Long id,
                                                   @Valid @RequestBody StockRequestDto request) {
        return ResponseEntity.ok(stockService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable @Positive Long id) {
        stockService.delete(id);
        return ResponseEntity.noContent().build();
    }

    /** "+" / "-" butonları (Admin ve Çalışan). Gövde: {"amount": 1} veya {"amount": -1} */
    @PatchMapping("/{id}/quantity")
    public ResponseEntity<StockResponseDto> changeQuantity(@PathVariable @Positive Long id,
                                                           @Valid @RequestBody StockQuantityChangeDto request) {
        return ResponseEntity.ok(stockService.changeQuantity(id, request));
    }

    /** Stok miktar takibi: ürüne ait hareket geçmişi (en yeni önce). */
    @GetMapping("/{id}/movements")
    public ResponseEntity<List<StockMovementResponseDto>> listMovements(@PathVariable @Positive Long id) {
        return ResponseEntity.ok(stockService.listMovements(id));
    }
}
