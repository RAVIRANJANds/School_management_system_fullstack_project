package com.school.management.service;

import com.school.management.config.LibraryProperties;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

/** Plain unit test: no Spring, no database - just Java. Runs in milliseconds. */
class FineCalculatorTest {

    private final FineCalculator calculator =
            new FineCalculator(new LibraryProperties(new BigDecimal("5.00"), 14, 3));

    private final LocalDate due = LocalDate.of(2026, 12, 10);

    @Test
    @DisplayName("Returned on the due date -> no fine")
    void onTime() {
        assertThat(calculator.calculate(due, due)).isEqualByComparingTo("0.00");
    }

    @Test
    @DisplayName("Returned early -> no fine (never negative)")
    void early() {
        assertThat(calculator.calculate(due, due.minusDays(3))).isEqualByComparingTo("0.00");
        assertThat(calculator.daysLate(due, due.minusDays(3))).isZero();
    }

    @Test
    @DisplayName("Returned 4 days late at 5.00/day -> 20.00")
    void late() {
        assertThat(calculator.daysLate(due, due.plusDays(4))).isEqualTo(4);
        assertThat(calculator.calculate(due, due.plusDays(4))).isEqualByComparingTo("20.00");
    }
}
