package com.school.management.service;

import com.school.management.dto.request.BusAllocationRequest;
import com.school.management.entity.*;
import com.school.management.enums.BusStatus;
import com.school.management.enums.StudentStatus;
import com.school.management.exception.BusinessRuleException;
import com.school.management.repository.BusRepository;
import com.school.management.repository.StudentBusAllocationRepository;
import com.school.management.repository.StudentRepository;
import com.school.management.service.impl.BusAllocationServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BusAllocationServiceImplTest {

    @Mock
    private StudentBusAllocationRepository allocationRepository;
    @Mock
    private BusRepository busRepository;
    @Mock
    private StudentRepository studentRepository;

    private BusAllocationServiceImpl service;
    private Student student;
    private Bus bus;

    @BeforeEach
    void setUp() {
        service = new BusAllocationServiceImpl(allocationRepository, busRepository, studentRepository, Clock.systemUTC());
        SchoolClass c = new SchoolClass();
        c.setName("Grade 5");
        Section section = new Section();
        section.setSchoolClass(c);
        student = new Student();
        student.setId(1L);
        student.setStatus(StudentStatus.ACTIVE);
        student.setSection(section);

        BusRoute route = new BusRoute();
        route.setId(4L);
        bus = new Bus();
        bus.setId(2L);
        bus.setRegistrationNumber("KA01AB1234");
        bus.setCapacity(30);
        bus.setStatus(BusStatus.ACTIVE);
        bus.setRoute(route);
    }

    @Test
    void rejectsWhenBusIsFull() {
        when(studentRepository.findWithDetailsById(1L)).thenReturn(Optional.of(student));
        when(busRepository.findByIdForUpdate(2L)).thenReturn(Optional.of(bus));
        when(allocationRepository.countByBusIdAndActiveTrue(2L)).thenReturn(30L);

        assertThatThrownBy(() -> service.allocate(new BusAllocationRequest(1L, 2L, null, null)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("full");
        verify(allocationRepository, never()).save(any());
    }

    @Test
    void rejectsSecondActiveAllocation() {
        when(studentRepository.findWithDetailsById(1L)).thenReturn(Optional.of(student));
        when(allocationRepository.existsByStudentIdAndActiveTrue(1L)).thenReturn(true);

        assertThatThrownBy(() -> service.allocate(new BusAllocationRequest(1L, 2L, null, null)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("already has an active");
        verify(busRepository, never()).findByIdForUpdate(any());
    }

    @Test
    void allocatesWhenSeatAvailable() {
        when(studentRepository.findWithDetailsById(1L)).thenReturn(Optional.of(student));
        when(busRepository.findByIdForUpdate(2L)).thenReturn(Optional.of(bus));
        when(allocationRepository.countByBusIdAndActiveTrue(2L)).thenReturn(29L);
        when(allocationRepository.save(any(StudentBusAllocation.class))).thenAnswer(inv -> inv.getArgument(0));

        var response = service.allocate(new BusAllocationRequest(1L, 2L, "Gate 3", null));

        assertThat(response.active()).isTrue();
        assertThat(response.pickupStop()).isEqualTo("Gate 3");
    }
}
