package com.vahan.oneops.project;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class OrderNumbersTest {

    @Test
    void financialYearRunsAprilToMarch() {
        assertEquals("2026-27", OrderNumbers.financialYear(LocalDate.of(2026, 4, 1)));
        assertEquals("2026-27", OrderNumbers.financialYear(LocalDate.of(2026, 12, 7)));
        assertEquals("2026-27", OrderNumbers.financialYear(LocalDate.of(2027, 3, 31)));
        assertEquals("2027-28", OrderNumbers.financialYear(LocalDate.of(2027, 4, 1)));
        assertEquals("2099-00", OrderNumbers.financialYear(LocalDate.of(2099, 6, 1)));
    }

    @Test
    void nextCountsUpWithinTheYearAndRestartsInANewOne() {
        assertEquals(1, OrderNumbers.next(List.of(), "2026-27"));
        assertEquals(8, OrderNumbers.next(List.of("ORD/007/2026-27", "ORD/002/2026-27", "ORD/030/2025-26", "junk"), "2026-27"));
        assertEquals(1, OrderNumbers.next(List.of("ORD/030/2025-26"), "2026-27"));
        assertEquals("ORD/001/2026-27", OrderNumbers.format(1, "2026-27"));
        assertEquals("ORD/1000/2026-27", OrderNumbers.format(1000, "2026-27"));
    }
}
