package com.school.management.service;

import com.school.management.config.LibraryProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * Late-return fine = days late x fine per day (app.library.fine-per-day).
 * A tiny, pure class: easy to unit-test without any database.
 */
@Component
@RequiredArgsConstructor
public class FineCalculator {

    private final LibraryProperties properties;

    public long daysLate(LocalDate dueDate, LocalDate returnDate) {
        return Math.max(0, ChronoUnit.DAYS.between(dueDate, returnDate));
    }

    public BigDecimal calculate(LocalDate dueDate, LocalDate returnDate) {
        long days = daysLate(dueDate, returnDate);
        return properties.finePerDay()
                .multiply(BigDecimal.valueOf(days))
                .setScale(2, RoundingMode.HALF_UP);
    }
}
