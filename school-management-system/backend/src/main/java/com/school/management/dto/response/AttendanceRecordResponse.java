package com.school.management.dto.response;

import com.school.management.enums.AttendanceStatus;

import java.time.LocalDate;

/** id and status are null when the person has not been marked yet for that date. */
public record AttendanceRecordResponse(
        Long id, Long personId, String personName, Integer rollNumber, LocalDate date,
        AttendanceStatus status, String remarks, String markedBy, Long sectionId, String sectionName) {
}
