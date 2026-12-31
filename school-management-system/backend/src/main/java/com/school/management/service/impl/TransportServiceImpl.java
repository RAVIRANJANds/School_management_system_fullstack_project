package com.school.management.service.impl;

import com.school.management.dto.request.BusRequest;
import com.school.management.dto.request.BusRouteRequest;
import com.school.management.dto.request.DriverRequest;
import com.school.management.dto.request.UpdateTransportFeeRequest;
import com.school.management.dto.response.*;
import com.school.management.entity.Bus;
import com.school.management.entity.BusRoute;
import com.school.management.entity.Driver;
import com.school.management.enums.BusStatus;
import com.school.management.exception.BusinessRuleException;
import com.school.management.exception.DuplicateResourceException;
import com.school.management.exception.ResourceNotFoundException;
import com.school.management.mapper.TransportMapper;
import com.school.management.repository.BusRepository;
import com.school.management.repository.BusRouteRepository;
import com.school.management.repository.DriverRepository;
import com.school.management.repository.StudentBusAllocationRepository;
import com.school.management.repository.StudentBusAllocationRepository.BusOccupancyView;
import com.school.management.service.TransportService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class TransportServiceImpl implements TransportService {

    private final DriverRepository driverRepository;
    private final BusRouteRepository routeRepository;
    private final BusRepository busRepository;
    private final StudentBusAllocationRepository allocationRepository;

    // ================================================================ drivers

    @Override
    @Transactional
    public DriverResponse createDriver(DriverRequest request) {
        if (driverRepository.existsByLicenseNumber(request.licenseNumber().trim())) {
            throw new DuplicateResourceException("A driver with license " + request.licenseNumber() + " already exists");
        }
        Driver d = new Driver();
        apply(d, request);
        return TransportMapper.toResponse(driverRepository.save(d));
    }

    @Override
    @Transactional(readOnly = true)
    public List<DriverResponse> getDrivers() {
        return driverRepository.findAll(Sort.by("fullName")).stream().map(TransportMapper::toResponse).toList();
    }

    @Override
    @Transactional
    public DriverResponse updateDriver(Long id, DriverRequest request) {
        Driver d = findDriver(id);
        if (driverRepository.existsByLicenseNumberAndIdNot(request.licenseNumber().trim(), id)) {
            throw new DuplicateResourceException("A driver with license " + request.licenseNumber() + " already exists");
        }
        apply(d, request);
        return TransportMapper.toResponse(d);
    }

    @Override
    @Transactional
    public void deleteDriver(Long id) {
        driverRepository.delete(findDriver(id)); // buses.driver_id is set to NULL by the FK
    }

    // ================================================================ routes

    @Override
    @Transactional
    public BusRouteResponse createRoute(BusRouteRequest request) {
        String code = request.routeCode().trim().toUpperCase();
        if (routeRepository.existsByRouteCode(code)) {
            throw new DuplicateResourceException("Route code " + code + " already exists");
        }
        BusRoute r = new BusRoute();
        apply(r, request, code);
        return TransportMapper.toResponse(routeRepository.save(r));
    }

    @Override
    @Transactional(readOnly = true)
    public List<BusRouteResponse> getRoutes() {
        return routeRepository.findAll(Sort.by("routeCode")).stream().map(TransportMapper::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public BusRouteResponse getRoute(Long id) {
        return TransportMapper.toResponse(findRoute(id));
    }

    @Override
    @Transactional
    public BusRouteResponse updateRoute(Long id, BusRouteRequest request) {
        BusRoute r = findRoute(id);
        String code = request.routeCode().trim().toUpperCase();
        if (routeRepository.existsByRouteCodeAndIdNot(code, id)) {
            throw new DuplicateResourceException("Route code " + code + " already exists");
        }
        apply(r, request, code);
        return TransportMapper.toResponse(r);
    }

    @Override
    @Transactional
    public BusRouteResponse updateTransportFee(Long routeId, UpdateTransportFeeRequest request) {
        BusRoute r = findRoute(routeId);
        log.info("Transport fee of route {} changed {} -> {}", r.getRouteCode(), r.getMonthlyFee(), request.monthlyFee());
        r.setMonthlyFee(request.monthlyFee());
        return TransportMapper.toResponse(r);
    }

    @Override
    @Transactional
    public void deleteRoute(Long id) {
        BusRoute r = findRoute(id);
        if (!busRepository.findByRouteId(id).isEmpty()) {
            throw new BusinessRuleException("Remove the buses from this route first");
        }
        routeRepository.delete(r);
    }

    // ================================================================ buses

    @Override
    @Transactional
    public BusResponse createBus(BusRequest request) {
        String reg = request.registrationNumber().trim().toUpperCase();
        if (busRepository.existsByRegistrationNumber(reg)) {
            throw new DuplicateResourceException("Bus " + reg + " already exists");
        }
        if (request.driverId() != null && busRepository.existsByDriverId(request.driverId())) {
            throw new BusinessRuleException("This driver is already assigned to another bus");
        }
        Bus b = new Bus();
        apply(b, request, reg);
        return TransportMapper.toResponse(busRepository.save(b), 0);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<BusResponse> getBuses(Pageable pageable) {
        Page<Bus> page = busRepository.findAll(pageable);
        List<Long> ids = page.getContent().stream().map(Bus::getId).toList();
        Map<Long, Long> occupancy = ids.isEmpty() ? Map.of() : allocationRepository.countActiveByBusIds(ids).stream()
                .collect(Collectors.toMap(BusOccupancyView::getBusId, BusOccupancyView::getTotal));
        return PageResponse.from(page.map(b -> TransportMapper.toResponse(b, occupancy.getOrDefault(b.getId(), 0L))));
    }

    @Override
    @Transactional(readOnly = true)
    public BusResponse getBus(Long id) {
        Bus b = findBus(id);
        return TransportMapper.toResponse(b, allocationRepository.countByBusIdAndActiveTrue(id));
    }

    @Override
    @Transactional
    public BusResponse updateBus(Long id, BusRequest request) {
        Bus b = findBus(id);
        String reg = request.registrationNumber().trim().toUpperCase();
        if (busRepository.existsByRegistrationNumberAndIdNot(reg, id)) {
            throw new DuplicateResourceException("Bus " + reg + " already exists");
        }
        if (request.driverId() != null && busRepository.existsByDriverIdAndIdNot(request.driverId(), id)) {
            throw new BusinessRuleException("This driver is already assigned to another bus");
        }
        long occupied = allocationRepository.countByBusIdAndActiveTrue(id);
        if (request.capacity() < occupied) {
            throw new BusinessRuleException("Capacity cannot be below the " + occupied + " students already allocated");
        }
        apply(b, request, reg);
        return TransportMapper.toResponse(b, occupied);
    }

    @Override
    @Transactional
    public void deleteBus(Long id) {
        Bus b = findBus(id);
        if (allocationRepository.existsByBusIdAndActiveTrue(id)) {
            throw new BusinessRuleException("End the active student allocations of this bus first");
        }
        busRepository.delete(b);
        busRepository.flush(); // past allocations still reference the bus -> 409
    }

    // ================================================================ helpers

    private void apply(Driver d, DriverRequest r) {
        d.setFullName(r.fullName().trim());
        d.setLicenseNumber(r.licenseNumber().trim());
        d.setPhone(r.phone());
        d.setLicenseExpiry(r.licenseExpiry());
        d.setAddress(r.address());
    }

    private void apply(BusRoute route, BusRouteRequest r, String code) {
        route.setRouteCode(code);
        route.setName(r.name().trim());
        route.setStartPoint(r.startPoint().trim());
        route.setEndPoint(r.endPoint().trim());
        route.setStops(r.stops());
        route.setMonthlyFee(r.monthlyFee());
    }

    private void apply(Bus b, BusRequest r, String reg) {
        b.setRegistrationNumber(reg);
        b.setModel(r.model());
        b.setCapacity(r.capacity());
        b.setStatus(r.status() != null ? r.status() : BusStatus.ACTIVE);
        b.setDriver(r.driverId() == null ? null : findDriver(r.driverId()));
        b.setRoute(r.routeId() == null ? null : findRoute(r.routeId()));
    }

    private Driver findDriver(Long id) {
        return driverRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Driver", id));
    }

    private BusRoute findRoute(Long id) {
        return routeRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Bus route", id));
    }

    private Bus findBus(Long id) {
        return busRepository.findWithDetailsById(id).orElseThrow(() -> new ResourceNotFoundException("Bus", id));
    }
}
