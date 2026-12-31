package com.school.management.dto.request;

import com.school.management.enums.BusStatus;
import jakarta.validation.constraints.*;

public record BusRequest(
        @NotBlank @Size(max = 20) String registrationNumber,
        @Size(max = 50) String model,
        @NotNull @Min(1) @Max(100) Integer capacity,
        Long driverId,
        Long routeId,
        BusStatus status) {
}
