package com.school.management.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record DashboardStatsResponse(
        long totalStudents, long activeStudents, long totalTeachers, long totalClasses,
        long totalBookTitles, long totalBookCopies, long booksIssued, long overdueBooks,
        long totalBuses, long activeBuses, long studentsUsingTransport,
        BigDecimal outstandingFees, BigDecimal collectedThisMonth, long overdueFees,
        long todayPresent, long todayAbsent, long todayMarked,
        LocalDateTime generatedAt) {
}
