package com.school.management.controller;

import com.school.management.dto.request.MarkStudentAttendanceRequest;
import com.school.management.dto.request.MarkTeacherAttendanceRequest;
import com.school.management.dto.response.*;
import com.school.management.service.AttendanceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.YearMonth;

/** Teachers may mark/view attendance only for sections they teach. Dates use yyyy-MM-dd. */
@Tag(name = "Attendance")
@Validated
@RestController
@RequestMapping("/api/v1/attendance")
@RequiredArgsConstructor
public class AttendanceController {

    private final AttendanceService attendanceService;

    // ------------------------------------------------------------ students
    @Operation(summary = "Mark or correct attendance for a section on a date")
    @PostMapping("/students")
    @PreAuthorize("hasRole('ADMIN') or @accessGuard.teachesSection(#request.sectionId())")
    public ResponseEntity<ApiResponse<DailyAttendanceResponse>> markStudents(
            @Valid @RequestBody MarkStudentAttendanceRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Attendance saved", attendanceService.markStudentAttendance(request)));
    }

    @Operation(summary = "Daily attendance sheet of a section (includes unmarked students)")
    @GetMapping("/students/daily")
    @PreAuthorize("hasRole('ADMIN') or @accessGuard.teachesSection(#sectionId)")
    public ResponseEntity<ApiResponse<DailyAttendanceResponse>> dailyStudents(
            @RequestParam Long sectionId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(ApiResponse.ok(attendanceService.getDailyStudentAttendance(sectionId, date)));
    }

    @Operation(summary = "Attendance history of a student (default: last 30 days)")
    @GetMapping("/students/{studentId}/history")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER') or @accessGuard.isOwnStudent(#studentId)")
    public ResponseEntity<ApiResponse<PageResponse<AttendanceRecordResponse>>> studentHistory(
            @PathVariable Long studentId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @ParameterObject @PageableDefault(size = 31, sort = "attendanceDate", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok(attendanceService.getStudentHistory(studentId, from, to, pageable)));
    }

    @Operation(summary = "Monthly attendance report of a section")
    @GetMapping("/students/report/monthly")
    @PreAuthorize("hasRole('ADMIN') or @accessGuard.teachesSection(#sectionId)")
    public ResponseEntity<ApiResponse<MonthlyAttendanceReportResponse>> monthlyStudents(
            @RequestParam Long sectionId,
            @RequestParam @Min(2000) @Max(2100) int year,
            @RequestParam @Min(1) @Max(12) int month) {
        return ResponseEntity.ok(ApiResponse.ok(attendanceService.getMonthlyStudentReport(sectionId, YearMonth.of(year, month))));
    }

    // ------------------------------------------------------------ teachers
    @PostMapping("/teachers")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<DailyAttendanceResponse>> markTeachers(
            @Valid @RequestBody MarkTeacherAttendanceRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Attendance saved", attendanceService.markTeacherAttendance(request)));
    }

    @GetMapping("/teachers/daily")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<DailyAttendanceResponse>> dailyTeachers(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(ApiResponse.ok(attendanceService.getDailyTeacherAttendance(date)));
    }

    @GetMapping("/teachers/{teacherId}/history")
    @PreAuthorize("hasRole('ADMIN') or @accessGuard.isSelfTeacher(#teacherId)")
    public ResponseEntity<ApiResponse<PageResponse<AttendanceRecordResponse>>> teacherHistory(
            @PathVariable Long teacherId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @ParameterObject @PageableDefault(size = 31, sort = "attendanceDate", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok(attendanceService.getTeacherHistory(teacherId, from, to, pageable)));
    }

    @GetMapping("/teachers/report/monthly")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<MonthlyAttendanceReportResponse>> monthlyTeachers(
            @RequestParam @Min(2000) @Max(2100) int year,
            @RequestParam @Min(1) @Max(12) int month) {
        return ResponseEntity.ok(ApiResponse.ok(attendanceService.getMonthlyTeacherReport(YearMonth.of(year, month))));
    }
}
