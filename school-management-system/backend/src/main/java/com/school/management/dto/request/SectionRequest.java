package com.school.management.dto.request;

import jakarta.validation.constraints.*;

public record SectionRequest(
        @NotBlank @Size(max = 10) String name,
        @NotNull @Positive @Max(200) Integer capacity,
        @Size(max = 20) String roomNumber,
        Long classTeacherId) {
}
