package com.school.management.service.impl;

import com.school.management.dto.response.DashboardStatsResponse;
import com.school.management.enums.*;
import com.school.management.redis.CacheNames;
import com.school.management.repository.*;
import com.school.management.service.DashboardService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * The dashboard runs ~15 COUNT/SUM queries. It is opened often, and numbers that
 * are up to 5 minutes old are fine - a classic caching case. The 5-minute TTL is
 * set in RedisCacheConfig; there is no explicit eviction.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DashboardServiceImpl implements DashboardService {

    private final StudentRepository studentRepository;
    private final TeacherRepository teacherRepository;
    private final SchoolClassRepository classRepository;
    private final BookRepository bookRepository;
    private final BookIssueRepository issueRepository;
    private final BusRepository busRepository;
    private final StudentBusAllocationRepository allocationRepository;
    private final FeeRepository feeRepository;
    private final FeePaymentRepository paymentRepository;
    private final StudentAttendanceRepository attendanceRepository;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    @Cacheable(cacheNames = CacheNames.DASHBOARD, key = "'stats'")
    public DashboardStatsResponse getStats() {
        long start = System.currentTimeMillis();
        LocalDate today = LocalDate.now(clock);
        LocalDateTime monthStart = today.withDayOfMonth(1).atStartOfDay();

        DashboardStatsResponse stats = new DashboardStatsResponse(
                studentRepository.count(),
                studentRepository.countByStatus(StudentStatus.ACTIVE),
                teacherRepository.countByStatus(EmploymentStatus.ACTIVE),
                classRepository.count(),
                bookRepository.count(),
                bookRepository.sumTotalCopies(),
                issueRepository.countByStatus(IssueStatus.ISSUED),
                issueRepository.countByStatusAndDueDateBefore(IssueStatus.ISSUED, today),
                busRepository.count(),
                busRepository.countByStatus(BusStatus.ACTIVE),
                allocationRepository.countByActiveTrue(),
                feeRepository.sumOutstanding(),
                paymentRepository.sumCollectedBetween(monthStart, monthStart.plusMonths(1)),
                feeRepository.countByStatus(PaymentStatus.OVERDUE),
                attendanceRepository.countByAttendanceDateAndStatus(today, AttendanceStatus.PRESENT)
                        + attendanceRepository.countByAttendanceDateAndStatus(today, AttendanceStatus.LATE),
                attendanceRepository.countByAttendanceDateAndStatus(today, AttendanceStatus.ABSENT),
                attendanceRepository.countByAttendanceDate(today),
                LocalDateTime.now(clock));
        log.info("Dashboard stats computed from MySQL in {} ms (cache miss)", System.currentTimeMillis() - start);
        return stats;
    }
}
