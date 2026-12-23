package com.peyzaj.peyzajtakipserver.enums;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class ProjectPeriodTest {

    private static final LocalDateTime START = LocalDateTime.of(2026, 12, 28, 10, 0);

    @Test
    void customPeriodUsesGivenIntervalAndUnit() {
        assertThat(ProjectPeriod.CUSTOM.nextDateTime(START, 10, PeriodUnit.DAY)).isEqualTo(START.plusDays(10));
        assertThat(ProjectPeriod.CUSTOM.nextDateTime(START, 3, PeriodUnit.WEEK)).isEqualTo(START.plusWeeks(3));
        assertThat(ProjectPeriod.CUSTOM.nextDateTime(START, 2, PeriodUnit.MONTH)).isEqualTo(START.plusMonths(2));
        assertThat(ProjectPeriod.CUSTOM.nextDateTime(START, 2, PeriodUnit.YEAR)).isEqualTo(START.plusYears(2));
    }

    @Test
    void fixedPeriodsIgnoreCustomFields() {
        assertThat(ProjectPeriod.NONE.nextDateTime(START, null, null)).isNull();
        assertThat(ProjectPeriod.WEEKLY.nextDateTime(START, null, null)).isEqualTo(START.plusWeeks(1));
    }
}
