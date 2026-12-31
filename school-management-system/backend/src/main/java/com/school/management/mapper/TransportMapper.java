package com.school.management.mapper;

import com.school.management.dto.response.BusAllocationResponse;
import com.school.management.dto.response.BusResponse;
import com.school.management.dto.response.BusRouteResponse;
import com.school.management.dto.response.DriverResponse;
import com.school.management.entity.*;

public final class TransportMapper {

    private TransportMapper() {
    }

    public static DriverResponse toResponse(Driver d) {
        return new DriverResponse(d.getId(), d.getFullName(), d.getLicenseNumber(), d.getPhone(),
                d.getLicenseExpiry(), d.getAddress());
    }

    public static BusRouteResponse toResponse(BusRoute r) {
        return new BusRouteResponse(r.getId(), r.getRouteCode(), r.getName(), r.getStartPoint(), r.getEndPoint(),
                r.getStops(), r.getMonthlyFee());
    }

    public static BusResponse toResponse(Bus b, long occupiedSeats) {
        Driver d = b.getDriver();
        BusRoute r = b.getRoute();
        return new BusResponse(b.getId(), b.getRegistrationNumber(), b.getModel(), b.getCapacity(),
                occupiedSeats, Math.max(0, b.getCapacity() - occupiedSeats), b.getStatus(),
                d != null ? d.getId() : null, d != null ? d.getFullName() : null, d != null ? d.getPhone() : null,
                r != null ? r.getId() : null, r != null ? r.getRouteCode() : null, r != null ? r.getName() : null);
    }

    public static BusAllocationResponse toResponse(StudentBusAllocation a, String className) {
        Student s = a.getStudent();
        Bus b = a.getBus();
        BusRoute r = b.getRoute();
        return new BusAllocationResponse(a.getId(), s.getId(), s.getFullName(), s.getAdmissionNumber(), className,
                b.getId(), b.getRegistrationNumber(),
                r != null ? r.getId() : null, r != null ? r.getName() : null, r != null ? r.getMonthlyFee() : null,
                a.getPickupStop(), a.getStartDate(), a.getEndDate(), a.isActive());
    }
}
