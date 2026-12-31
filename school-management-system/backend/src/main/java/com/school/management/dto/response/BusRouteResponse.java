package com.school.management.dto.response;

import java.math.BigDecimal;

public record BusRouteResponse(Long id, String routeCode, String name, String startPoint, String endPoint,
                               String stops, BigDecimal monthlyFee) {
}
