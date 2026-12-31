package com.school.management.dto.request;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record BusRouteRequest(
        @NotBlank @Size(max = 20) String routeCode,
        @NotBlank @Size(max = 100) String name,
        @NotBlank @Size(max = 100) String startPoint,
        @NotBlank @Size(max = 100) String endPoint,
        @Size(max = 1000) String stops,
        @NotNull @DecimalMin("0.00") @Digits(integer = 8, fraction = 2) BigDecimal monthlyFee) {
}
