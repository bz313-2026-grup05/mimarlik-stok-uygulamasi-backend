package com.peyzaj.peyzajtakipserver.enums;

import java.time.LocalDateTime;

public enum ProjectPeriod {
    NONE,       // Tek seferlik
    WEEKLY,     // Haftalık
    BIWEEKLY,   // 2 haftada bir
    MONTHLY,    // Aylık
    QUARTERLY,  // 3 aylık (mevsimlik)
    YEARLY,     // Yıllık
    CUSTOM;     // Özel: aralık ve birim bakım kaydında tutulur

    public LocalDateTime nextDateTime(LocalDateTime current, Integer customInterval, PeriodUnit customUnit) {
        return switch (this) {
            case NONE -> null;
            case WEEKLY -> current.plusWeeks(1);
            case BIWEEKLY -> current.plusWeeks(2);
            case MONTHLY -> current.plusMonths(1);
            case QUARTERLY -> current.plusMonths(3);
            case YEARLY -> current.plusYears(1);
            case CUSTOM -> customUnit.addTo(current, customInterval);
        };
    }
}
