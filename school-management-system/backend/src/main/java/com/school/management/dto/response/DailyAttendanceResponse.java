package com.school.management.dto.response;

import java.time.LocalDate;
import java.util.List;

public record DailyAttendanceResponse(
        LocalDate date, Long sectionId, String sectionName,
        int total, long present, long absent, long late, long leave, long unmarked,
        List<AttendanceRecordResponse> records) {
}
