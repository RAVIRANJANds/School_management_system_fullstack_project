package com.school.management.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;

/** Library business settings from "app.library.*" in application.yml. */
@Validated
@ConfigurationProperties(prefix = "app.library")
public record LibraryProperties(
        @NotNull BigDecimal finePerDay,
        @Min(1) int loanDays,
        @Min(1) int maxActiveIssuesPerStudent) {
}
