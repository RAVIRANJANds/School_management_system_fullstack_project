package com.school.management.dto.response;

import com.school.management.enums.BusStatus;

public record BusResponse(
        Long id, String registrationNumber, String model, Integer capacity,
        long occupiedSeats, long availableSeats, BusStatus status,
        Long driverId, String driverName, String driverPhone,
        Long routeId, String routeCode, String routeName) {
}
