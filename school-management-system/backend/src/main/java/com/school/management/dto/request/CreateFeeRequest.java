package com.school.management.dto.request;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

/** An individual (ad-hoc) fee for one student, e.g. a lost-ID-card charge. */
public record CreateFeeRequest(
        @NotNull Long studentId,
        @NotBlank @Size(max = 255) String description,
        @NotNull @DecimalMin("0.01") @Digits(integer = 8, fraction = 2) BigDecimal amount,
        @NotNull LocalDate dueDate) {
}
