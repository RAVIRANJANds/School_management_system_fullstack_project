package com.school.management.service.impl;

import com.school.management.dto.request.BusAllocationRequest;
import com.school.management.dto.response.BusAllocationResponse;
import com.school.management.entity.Bus;
import com.school.management.entity.Student;
import com.school.management.entity.StudentBusAllocation;
import com.school.management.enums.BusStatus;
import com.school.management.enums.StudentStatus;
import com.school.management.exception.BusinessRuleException;
import com.school.management.exception.ResourceNotFoundException;
import com.school.management.mapper.TransportMapper;
import com.school.management.repository.BusRepository;
import com.school.management.repository.StudentBusAllocationRepository;
import com.school.management.repository.StudentRepository;
import com.school.management.service.BusAllocationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class BusAllocationServiceImpl implements BusAllocationService {

    private final StudentBusAllocationRepository allocationRepository;
    private final BusRepository busRepository;
    private final StudentRepository studentRepository;
    private final Clock clock;

    /**
     * Capacity rule under concurrency: we LOCK the bus row first (SELECT ... FOR UPDATE).
     * A second request for the same bus waits here until we commit, then sees the
     * updated count. Without the lock both could read "29 of 30" and both insert.
     */
    @Override
    @Transactional
    public BusAllocationResponse allocate(BusAllocationRequest request) {
        Student student = studentRepository.findWithDetailsById(request.studentId())
                .orElseThrow(() -> new ResourceNotFoundException("Student", request.studentId()));
        if (student.getStatus() != StudentStatus.ACTIVE) {
            throw new BusinessRuleException("Only ACTIVE students can be allocated to a bus");
        }
        // Rule: only one active allocation per student (also enforced by a unique index)
        if (allocationRepository.existsByStudentIdAndActiveTrue(student.getId())) {
            throw new BusinessRuleException("Student already has an active bus allocation. End it first");
        }

        Bus bus = busRepository.findByIdForUpdate(request.busId())
                .orElseThrow(() -> new ResourceNotFoundException("Bus", request.busId()));
        if (bus.getStatus() != BusStatus.ACTIVE) {
            throw new BusinessRuleException("Bus " + bus.getRegistrationNumber() + " is not in service (" + bus.getStatus() + ")");
        }
        if (bus.getRoute() == null) {
            throw new BusinessRuleException("Bus " + bus.getRegistrationNumber() + " is not assigned to a route yet");
        }
        // Rule: a bus cannot exceed its seating capacity
        long occupied = allocationRepository.countByBusIdAndActiveTrue(bus.getId());
        if (occupied >= bus.getCapacity()) {
            throw new BusinessRuleException("Bus " + bus.getRegistrationNumber() + " is full (" + bus.getCapacity() + " seats)");
        }

        StudentBusAllocation a = new StudentBusAllocation();
        a.setStudent(student);
        a.setBus(bus);
        a.setPickupStop(request.pickupStop());
        a.setStartDate(request.startDate() != null ? request.startDate() : LocalDate.now(clock));
        a.setActive(true);
        StudentBusAllocation saved = allocationRepository.save(a);
        log.info("Allocated student {} to bus {} ({} / {} seats)", student.getId(), bus.getRegistrationNumber(),
                occupied + 1, bus.getCapacity());
        return TransportMapper.toResponse(saved, student.getSection().getSchoolClass().getName());
    }

    @Override
    @Transactional
    public BusAllocationResponse endAllocation(Long allocationId) {
        StudentBusAllocation a = allocationRepository.findWithDetailsById(allocationId)
                .orElseThrow(() -> new ResourceNotFoundException("Bus allocation", allocationId));
        if (!a.isActive()) {
            throw new BusinessRuleException("This allocation has already ended");
        }
        a.setActive(false);
        a.setEndDate(LocalDate.now(clock));
        return TransportMapper.toResponse(a, null);
    }

    @Override
    @Transactional(readOnly = true)
    public List<BusAllocationResponse> getByStudent(Long studentId) {
        if (!studentRepository.existsById(studentId)) {
            throw new ResourceNotFoundException("Student", studentId);
        }
        return allocationRepository.findByStudentIdOrderByStartDateDesc(studentId).stream()
                .map(a -> TransportMapper.toResponse(a, null))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<BusAllocationResponse> getStudentsOnBus(Long busId) {
        if (!busRepository.existsById(busId)) {
            throw new ResourceNotFoundException("Bus", busId);
        }
        return allocationRepository.findByBusIdAndActiveTrue(busId).stream()
                .map(a -> TransportMapper.toResponse(a, a.getStudent().getSection().getSchoolClass().getName()
                        + " - " + a.getStudent().getSection().getName()))
                .sorted(Comparator.comparing(BusAllocationResponse::studentName))
                .toList();
    }
}
