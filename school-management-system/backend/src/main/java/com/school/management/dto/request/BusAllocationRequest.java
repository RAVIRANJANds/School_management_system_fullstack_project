package com.school.management.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record BusAllocationRequest(
        @NotNull Long studentId,
        @NotNull Long busId,
        @Size(max = 100) String pickupStop,
        LocalDate startDate) {
}
