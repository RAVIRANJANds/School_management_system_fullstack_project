package com.school.management.dto.request;

import jakarta.validation.constraints.*;

import java.time.LocalDate;

public record DriverRequest(
        @NotBlank @Size(max = 100) String fullName,
        @NotBlank @Size(max = 30) String licenseNumber,
        @NotBlank @Pattern(regexp = "^[0-9+()\\- ]{7,20}$", message = "Invalid phone number") String phone,
        @NotNull @Future(message = "License must not be expired") LocalDate licenseExpiry,
        @Size(max = 255) String address) {
}
