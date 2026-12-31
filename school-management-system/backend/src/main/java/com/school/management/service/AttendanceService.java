package com.school.management.service;

import com.school.management.dto.request.MarkStudentAttendanceRequest;
import com.school.management.dto.request.MarkTeacherAttendanceRequest;
import com.school.management.dto.response.AttendanceRecordResponse;
import com.school.management.dto.response.DailyAttendanceResponse;
import com.school.management.dto.response.MonthlyAttendanceReportResponse;
import com.school.management.dto.response.PageResponse;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.time.YearMonth;

public interface AttendanceService {

    DailyAttendanceResponse markStudentAttendance(MarkStudentAttendanceRequest request);

    DailyAttendanceResponse getDailyStudentAttendance(Long sectionId, LocalDate date);

    PageResponse<AttendanceRecordResponse> getStudentHistory(Long studentId, LocalDate from, LocalDate to, Pageable pageable);

    MonthlyAttendanceReportResponse getMonthlyStudentReport(Long sectionId, YearMonth month);

    DailyAttendanceResponse markTeacherAttendance(MarkTeacherAttendanceRequest request);

    DailyAttendanceResponse getDailyTeacherAttendance(LocalDate date);

    PageResponse<AttendanceRecordResponse> getTeacherHistory(Long teacherId, LocalDate from, LocalDate to, Pageable pageable);

    MonthlyAttendanceReportResponse getMonthlyTeacherReport(YearMonth month);
}
