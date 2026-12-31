package com.school.management.controller;

import com.school.management.dto.request.*;
import com.school.management.dto.response.*;
import com.school.management.service.BusAllocationService;
import com.school.management.service.TransportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Business rule: ONLY transport managers may modify transport data.
 * Admins can read everything; students can read their own allocation.
 */
@Tag(name = "Transport")
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class TransportController {

    private static final String READ = "hasAnyRole('ADMIN','TRANSPORT_MANAGER')";
    private static final String WRITE = "hasRole('TRANSPORT_MANAGER')";

    private final TransportService transportService;
    private final BusAllocationService allocationService;

    // ------------------------------------------------------------ drivers
    @PostMapping("/drivers")
    @PreAuthorize(WRITE)
    public ResponseEntity<ApiResponse<DriverResponse>> createDriver(@Valid @RequestBody DriverRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Driver registered", transportService.createDriver(request)));
    }

    @GetMapping("/drivers")
    @PreAuthorize(READ)
    public ResponseEntity<ApiResponse<List<DriverResponse>>> drivers() {
        return ResponseEntity.ok(ApiResponse.ok(transportService.getDrivers()));
    }

    @PutMapping("/drivers/{id}")
    @PreAuthorize(WRITE)
    public ResponseEntity<ApiResponse<DriverResponse>> updateDriver(@PathVariable Long id, @Valid @RequestBody DriverRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Driver updated", transportService.updateDriver(id, request)));
    }

    @DeleteMapping("/drivers/{id}")
    @PreAuthorize(WRITE)
    public ResponseEntity<ApiResponse<Void>> deleteDriver(@PathVariable Long id) {
        transportService.deleteDriver(id);
        return ResponseEntity.ok(ApiResponse.message("Driver deleted"));
    }

    // ------------------------------------------------------------ routes
    @PostMapping("/routes")
    @PreAuthorize(WRITE)
    public ResponseEntity<ApiResponse<BusRouteResponse>> createRoute(@Valid @RequestBody BusRouteRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Route created", transportService.createRoute(request)));
    }

    @GetMapping("/routes")
    @PreAuthorize(READ)
    public ResponseEntity<ApiResponse<List<BusRouteResponse>>> routes() {
        return ResponseEntity.ok(ApiResponse.ok(transportService.getRoutes()));
    }

    @GetMapping("/routes/{id}")
    @PreAuthorize(READ)
    public ResponseEntity<ApiResponse<BusRouteResponse>> route(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(transportService.getRoute(id)));
    }

    @PutMapping("/routes/{id}")
    @PreAuthorize(WRITE)
    public ResponseEntity<ApiResponse<BusRouteResponse>> updateRoute(@PathVariable Long id, @Valid @RequestBody BusRouteRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Route updated", transportService.updateRoute(id, request)));
    }

    @Operation(summary = "Update the monthly transport fee of a route")
    @PatchMapping("/routes/{id}/fee")
    @PreAuthorize(WRITE)
    public ResponseEntity<ApiResponse<BusRouteResponse>> updateFee(@PathVariable Long id,
                                                                   @Valid @RequestBody UpdateTransportFeeRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Transport fee updated", transportService.updateTransportFee(id, request)));
    }

    @DeleteMapping("/routes/{id}")
    @PreAuthorize(WRITE)
    public ResponseEntity<ApiResponse<Void>> deleteRoute(@PathVariable Long id) {
        transportService.deleteRoute(id);
        return ResponseEntity.ok(ApiResponse.message("Route deleted"));
    }

    // ------------------------------------------------------------ buses
    @PostMapping("/buses")
    @PreAuthorize(WRITE)
    public ResponseEntity<ApiResponse<BusResponse>> createBus(@Valid @RequestBody BusRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Bus added", transportService.createBus(request)));
    }

    @GetMapping("/buses")
    @PreAuthorize(READ)
    public ResponseEntity<ApiResponse<PageResponse<BusResponse>>> buses(
            @ParameterObject @PageableDefault(size = 20, sort = "registrationNumber") Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok(transportService.getBuses(pageable)));
    }

    @GetMapping("/buses/{id}")
    @PreAuthorize(READ)
    public ResponseEntity<ApiResponse<BusResponse>> bus(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(transportService.getBus(id)));
    }

    @PutMapping("/buses/{id}")
    @PreAuthorize(WRITE)
    public ResponseEntity<ApiResponse<BusResponse>> updateBus(@PathVariable Long id, @Valid @RequestBody BusRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Bus updated", transportService.updateBus(id, request)));
    }

    @DeleteMapping("/buses/{id}")
    @PreAuthorize(WRITE)
    public ResponseEntity<ApiResponse<Void>> deleteBus(@PathVariable Long id) {
        transportService.deleteBus(id);
        return ResponseEntity.ok(ApiResponse.message("Bus deleted"));
    }

    @Operation(summary = "Students currently assigned to a bus")
    @GetMapping("/buses/{id}/students")
    @PreAuthorize(READ)
    public ResponseEntity<ApiResponse<List<BusAllocationResponse>>> studentsOnBus(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(allocationService.getStudentsOnBus(id)));
    }

    // ------------------------------------------------------------ allocations
    @Operation(summary = "Allocate a student to a bus (checks capacity and one-active-allocation rule)")
    @PostMapping("/bus-allocations")
    @PreAuthorize(WRITE)
    public ResponseEntity<ApiResponse<BusAllocationResponse>> allocate(@Valid @RequestBody BusAllocationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Student allocated", allocationService.allocate(request)));
    }

    @PostMapping("/bus-allocations/{id}/end")
    @PreAuthorize(WRITE)
    public ResponseEntity<ApiResponse<BusAllocationResponse>> endAllocation(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Allocation ended", allocationService.endAllocation(id)));
    }

    @GetMapping("/bus-allocations/student/{studentId}")
    @PreAuthorize(READ + " or @accessGuard.isOwnStudent(#studentId)")
    public ResponseEntity<ApiResponse<List<BusAllocationResponse>>> byStudent(@PathVariable Long studentId) {
        return ResponseEntity.ok(ApiResponse.ok(allocationService.getByStudent(studentId)));
    }
}
