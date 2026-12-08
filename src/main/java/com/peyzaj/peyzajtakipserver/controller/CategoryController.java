package com.peyzaj.peyzajtakipserver.controller;

import com.peyzaj.peyzajtakipserver.Dtos.CategoryRequestDto;
import com.peyzaj.peyzajtakipserver.Dtos.CategoryResponseDto;
import com.peyzaj.peyzajtakipserver.Dtos.StockResponseDto;
import com.peyzaj.peyzajtakipserver.service.CategoryService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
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
@RequestMapping("/api/categories")
@Validated
public class CategoryController {

    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    /**
     * GET /api/categories?name=agac&active=true
     * name: ada göre arama (opsiyonel). active: true = yalnız aktifler (Stoklar ekranındaki filtre butonları için),
     * false = yalnız pasifler, gönderilmezse hepsi.
     */
    @GetMapping
    public ResponseEntity<List<CategoryResponseDto>> list(@RequestParam(required = false) String name,
                                                          @RequestParam(required = false) Boolean active) {
        return ResponseEntity.ok(categoryService.list(name, active));
    }

    @GetMapping("/{id}")
    public ResponseEntity<CategoryResponseDto> getById(@PathVariable @Positive Long id) {
        return ResponseEntity.ok(categoryService.getById(id));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<CategoryResponseDto> create(@Valid @RequestBody CategoryRequestDto request) {
        CategoryResponseDto created = categoryService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.getId()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<CategoryResponseDto> update(@PathVariable @Positive Long id,
                                                      @Valid @RequestBody CategoryRequestDto request) {
        return ResponseEntity.ok(categoryService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable @Positive Long id) {
        categoryService.delete(id);
        return ResponseEntity.noContent().build();
    }

    /** Kategoriye bağlı stokları listeler. */
    @GetMapping("/{id}/stocks")
    public ResponseEntity<List<StockResponseDto>> listStocks(@PathVariable @Positive Long id) {
        return ResponseEntity.ok(categoryService.listStocks(id));
    }
}
