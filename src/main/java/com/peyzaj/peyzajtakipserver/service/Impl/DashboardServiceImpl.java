package com.peyzaj.peyzajtakipserver.service.Impl;

import com.peyzaj.peyzajtakipserver.Dtos.DashboardSummaryDto;
import com.peyzaj.peyzajtakipserver.Dtos.StockResponseDto;
import com.peyzaj.peyzajtakipserver.service.DashboardService;
import com.peyzaj.peyzajtakipserver.service.StockService;
import com.peyzaj.peyzajtakipserver.service.ProjectService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DashboardServiceImpl implements DashboardService {

    private final StockService stockService;
    private final ProjectService projectService;

    @Override
    public DashboardSummaryDto summary() {
        List<StockResponseDto> activeProducts = stockService.list(null, null, null, true);
        long criticalCount = activeProducts.stream()
                .filter(product -> product.getStatus() != null && product.getStatus().isAlert())
                .count();
        return DashboardSummaryDto.builder()
                .activeProductCount(activeProducts.size())
                .criticalStockCount(criticalCount)
                .todayTreatmentCount(projectService.getSummary().getTodayCount())
                .reservedProductQuantity(null)
                .inventoryValue(null)
                .build();
    }
}
