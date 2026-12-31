package com.school.management.service;

import com.school.management.dto.request.BusAllocationRequest;
import com.school.management.dto.response.BusAllocationResponse;

import java.util.List;

public interface BusAllocationService {

    BusAllocationResponse allocate(BusAllocationRequest request);

    BusAllocationResponse endAllocation(Long allocationId);

    List<BusAllocationResponse> getByStudent(Long studentId);

    List<BusAllocationResponse> getStudentsOnBus(Long busId);
}
