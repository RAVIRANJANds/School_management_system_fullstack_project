package com.school.management.dto.request;

import jakarta.validation.constraints.*;

public record SchoolClassRequest(
        @NotBlank @Size(max = 50) String name,
        @NotNull @Min(0) @Max(12) Integer gradeLevel,
        @NotBlank @Pattern(regexp = "^\\d{4}-\\d{4}$", message = "Use the format 2026-2027") String academicYear,
        @Size(max = 255) String description) {
}
