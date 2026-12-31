package com.school.management.dto.response;

import com.school.management.enums.IssueStatus;

import java.math.BigDecimal;
import java.time.LocalDate;

public record BookIssueResponse(
        Long id, Long bookId, String bookTitle, String isbn,
        Long studentId, String studentName, String admissionNumber,
        LocalDate issueDate, LocalDate dueDate, LocalDate returnDate,
        IssueStatus status, BigDecimal fineAmount, boolean overdue, long daysOverdue,
        String issuedBy, String returnedTo) {
}
