package com.school.management.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;

public record BusAllocationResponse(
        Long id, Long studentId, String studentName, String admissionNumber, String className,
        Long busId, String busRegistrationNumber, Long routeId, String routeName, BigDecimal monthlyFee,
        String pickupStop, LocalDate startDate, LocalDate endDate, boolean active) {
}
