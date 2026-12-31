package com.school.management.dto.response;

import java.util.List;

public record MonthlyAttendanceReportResponse(
        int year, int month, Long sectionId, String sectionName, List<Row> rows) {

    public record Row(Long personId, Integer rollNumber, String name,
                      long present, long absent, long late, long leave, long totalMarkedDays,
                      double attendancePercentage) {
    }
}
