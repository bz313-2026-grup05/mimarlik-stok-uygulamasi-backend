package com.peyzaj.peyzajtakipserver.controller;

import com.peyzaj.peyzajtakipserver.Dtos.DamageReportRequestDto;
import com.peyzaj.peyzajtakipserver.Dtos.StockMovementDto;
import com.peyzaj.peyzajtakipserver.enums.StockMovementType;
import com.peyzaj.peyzajtakipserver.service.StockMovementService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/stock-logs")
public class StockLogController {

    private final StockMovementService stockMovementService;

    @PostMapping("/damage")
    public ResponseEntity<StockMovementDto> reportDamage(@Valid @RequestBody DamageReportRequestDto request) {
        StockMovementDto movement = new StockMovementDto();
        movement.setProductTypeId(request.getProductTypeId());
        movement.setMovementType(StockMovementType.OUT);
        movement.setQuantity(request.getQuantity());
        movement.setMovementDate(LocalDateTime.now());
        movement.setDescription(request.getDescription() == null || request.getDescription().isBlank()
                ? "Hasar / fire bildirimi" : "Hasar / fire: " + request.getDescription().trim());
        return ResponseEntity.ok(stockMovementService.create(movement));
    }
}
