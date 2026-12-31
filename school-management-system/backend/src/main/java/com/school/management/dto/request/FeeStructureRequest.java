package com.school.management.dto.request;

import com.school.management.enums.FeeType;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record FeeStructureRequest(
        @NotNull Long classId,
        @NotNull FeeType feeType,
        @NotNull @DecimalMin("0.01") @Digits(integer = 8, fraction = 2) BigDecimal amount,
        @NotBlank @Pattern(regexp = "^\\d{4}-\\d{4}$", message = "Use the format 2026-2027") String academicYear,
        @Size(max = 255) String description) {
}
