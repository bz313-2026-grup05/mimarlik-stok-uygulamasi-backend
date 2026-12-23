package com.peyzaj.peyzajtakipserver.enums;

import java.time.LocalDateTime;

/** Özel (CUSTOM) bakım periyodunun birimi. */
public enum PeriodUnit {
    DAY,
    WEEK,
    MONTH,
    YEAR;

    public LocalDateTime addTo(LocalDateTime current, int interval) {
        return switch (this) {
            case DAY -> current.plusDays(interval);
            case WEEK -> current.plusWeeks(interval);
            case MONTH -> current.plusMonths(interval);
            case YEAR -> current.plusYears(interval);
        };
    }
}
