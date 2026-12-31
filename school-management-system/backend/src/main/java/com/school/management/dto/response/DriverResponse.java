package com.school.management.dto.response;

import java.time.LocalDate;

public record DriverResponse(Long id, String fullName, String licenseNumber, String phone,
                             LocalDate licenseExpiry, String address) {
}
