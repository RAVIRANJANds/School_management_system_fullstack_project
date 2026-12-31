package com.school.management.service;

import com.school.management.dto.request.BusRequest;
import com.school.management.dto.request.BusRouteRequest;
import com.school.management.dto.request.DriverRequest;
import com.school.management.dto.request.UpdateTransportFeeRequest;
import com.school.management.dto.response.*;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface TransportService {

    // drivers
    DriverResponse createDriver(DriverRequest request);

    List<DriverResponse> getDrivers();

    DriverResponse updateDriver(Long id, DriverRequest request);

    void deleteDriver(Long id);

    // routes
    BusRouteResponse createRoute(BusRouteRequest request);

    List<BusRouteResponse> getRoutes();

    BusRouteResponse getRoute(Long id);

    BusRouteResponse updateRoute(Long id, BusRouteRequest request);

    BusRouteResponse updateTransportFee(Long routeId, UpdateTransportFeeRequest request);

    void deleteRoute(Long id);

    // buses
    BusResponse createBus(BusRequest request);

    PageResponse<BusResponse> getBuses(Pageable pageable);

    BusResponse getBus(Long id);

    BusResponse updateBus(Long id, BusRequest request);

    void deleteBus(Long id);
}
